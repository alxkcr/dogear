package com.alexkuchar.dogear;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.Container.ExecResult;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MinIOContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.startupcheck.OneShotStartupCheckStrategy;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.images.builder.Transferable;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Object;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BackupApiTest {

    private static final String BUCKET = "dogear-backups";
    private static final String POSTGRES_IMAGE = "postgres:18.7-alpine";
    private static final String VAULT_IMAGE = "hashicorp/vault:2.2.2";
    private static final String VAULT_RAFT_CONFIG = """
            {"storage": {"raft": {"path": "/vault/file", "node_id": "vault"}},
             "listener": {"tcp": {"address": "0.0.0.0:8200", "tls_disable": true}},
             "api_addr": "http://127.0.0.1:8200",
             "cluster_addr": "http://127.0.0.1:8201",
             "disable_mlock": true}""";
    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);
    private static final ImageFromDockerfile BACKUP_IMAGE = new ImageFromDockerfile("dogear-backup:test", false)
            .withFileFromPath(".", Path.of("deploy/backup"));

    private final Network network = Network.newNetwork();
    private final PostgreSQLContainer postgres = new PostgreSQLContainer(POSTGRES_IMAGE)
            .withDatabaseName("dogear")
            .withNetwork(network)
            .withNetworkAliases("postgres");
    private final MinIOContainer silo = new MinIOContainer(
            DockerImageName.parse(TestcontainersConfiguration.SILO_IMAGE).asCompatibleSubstituteFor("minio/minio"))
            .withNetwork(network)
            .withNetworkAliases("silo");
    private final RaftVault vault = new RaftVault(network, "vault");
    private S3Client s3;
    private String roleId;
    private String secretId;

    @BeforeEach
    void setUp() throws Exception {
        postgres.start();
        silo.start();
        vault.start();
        s3 = S3Client.builder()
                .endpointOverride(URI.create(silo.getS3URL()))
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(silo.getUserName(), silo.getPassword())))
                .forcePathStyle(true)
                .build();
        s3.createBucket(b -> b.bucket(BUCKET));

        execIn(postgres, "psql", "-U", postgres.getUsername(), "-d", "dogear", "-c", """
                CREATE TABLE books (title text);
                INSERT INTO books VALUES ('Dune'), ('Momo');
                CREATE ROLE dogear_backup LOGIN PASSWORD 'backup-password' IN ROLE pg_read_all_data;
                """);

        vault.exec("sh", "/deploy/vault/setup-approle.sh");
        vault.exec("vault", "kv", "put", "secret/backup",
                "postgres.username=dogear_backup",
                "postgres.password=backup-password",
                "s3.access-key=" + silo.getUserName(),
                "s3.secret-key=" + silo.getPassword());
        roleId = vault.exec("vault", "read", "-field=role_id", "auth/approle/role/dogear-backup/role-id");
        secretId = vault.exec("vault", "write", "-f", "-field=secret_id", "auth/approle/role/dogear-backup/secret-id");
    }

    @AfterEach
    void tearDown() {
        s3.close();
        vault.stop();
        silo.stop();
        postgres.stop();
        network.close();
    }

    @Test
    void uploadsADatabaseDumpThatRestoresIntoAFreshPostgres() throws Exception {
        runBackup();

        var dumps = objects("postgres/");
        assertThat(dumps).hasSize(1);
        try (var fresh = new PostgreSQLContainer(POSTGRES_IMAGE).withDatabaseName("dogear")) {
            fresh.start();
            fresh.copyFileToContainer(Transferable.of(download(dumps.getFirst())), "/tmp/dogear.dump");

            execIn(fresh, "pg_restore", "--no-owner", "-U", fresh.getUsername(), "-d", "dogear", "/tmp/dogear.dump");

            assertThat(execIn(fresh, "psql", "-U", fresh.getUsername(), "-d", "dogear", "-tAc",
                    "SELECT string_agg(title, ',' ORDER BY title) FROM books"))
                    .isEqualTo("Dune,Momo");
        }
    }

    @Test
    void uploadsAVaultSnapshotThatRestoresIntoAFreshVault() throws Exception {
        vault.exec("vault", "kv", "put", "secret/dogear/app", "dogear.admin.password=restored-from-snapshot");

        runBackup();

        var snapshots = objects("vault/");
        assertThat(snapshots).hasSize(1);
        var fresh = new RaftVault(network, "vault-restore");
        try {
            fresh.start();
            fresh.copy(download(snapshots.getFirst()), "/tmp/vault.snap");

            fresh.exec("vault", "operator", "raft", "snapshot", "restore", "-force", "/tmp/vault.snap");
            fresh.unsealWithKeysOf(vault);

            assertThat(fresh.exec("vault", "kv", "get", "-field=dogear.admin.password", "secret/dogear/app"))
                    .isEqualTo("restored-from-snapshot");
        } finally {
            fresh.stop();
        }
    }

    @Test
    void deletesBackupsOlderThanFourteenDaysOnceTheNewOneIsUploaded() {
        var expired = stampDaysAgo(15);
        var kept = stampDaysAgo(13);
        upload("postgres/" + expired + ".dump", "postgres/" + kept + ".dump", "postgres/notes.txt",
                "vault/" + expired + ".snap", "vault/" + kept + ".snap");

        runBackup();

        assertThat(objects("postgres/"))
                .hasSize(3)
                .contains("postgres/" + kept + ".dump", "postgres/notes.txt")
                .doesNotContain("postgres/" + expired + ".dump");
        assertThat(objects("vault/"))
                .hasSize(2)
                .contains("vault/" + kept + ".snap")
                .doesNotContain("vault/" + expired + ".snap");
    }

    @Test
    void keepsExpiredBackupsWhenTheBackupFails() throws Exception {
        var expired = stampDaysAgo(15);
        upload("postgres/" + expired + ".dump", "vault/" + expired + ".snap");
        vault.exec("sh", "-c", "echo 'path \"secret/data/backup\" { capabilities = [\"read\"] }'"
                + " | vault policy write dogear-backup -");

        assertThatThrownBy(this::runBackup).hasStackTraceContaining("Container did not start correctly");

        assertThat(objects("postgres/")).contains("postgres/" + expired + ".dump");
        assertThat(objects("vault/")).containsExactly("vault/" + expired + ".snap");
    }

    private void runBackup() {
        try (var backup = new GenericContainer<>(BACKUP_IMAGE)
                .withNetwork(network)
                .withEnv("VAULT_ADDR", "http://vault:8200")
                .withEnv("VAULT_ROLE_ID", roleId)
                .withEnv("VAULT_SECRET_ID", secretId)
                .withEnv("PGHOST", "postgres")
                .withEnv("PGDATABASE", "dogear")
                .withEnv("BACKUP_S3_PROVIDER", "Minio")
                .withEnv("BACKUP_S3_ENDPOINT", "http://silo:9000")
                .withEnv("BACKUP_S3_BUCKET", BUCKET)
                .withCommand("backup")
                .withStartupCheckStrategy(new OneShotStartupCheckStrategy().withTimeout(Duration.ofMinutes(2)))) {
            backup.start();
        }
    }

    private List<String> objects(String prefix) {
        return s3.listObjectsV2(b -> b.bucket(BUCKET).prefix(prefix)).contents().stream()
                .map(S3Object::key)
                .sorted()
                .toList();
    }

    private void upload(String... keys) {
        for (var key : keys) {
            s3.putObject(b -> b.bucket(BUCKET).key(key), RequestBody.fromString(key));
        }
    }

    private static String stampDaysAgo(int days) {
        return STAMP.format(Instant.now().minus(Duration.ofDays(days)));
    }

    private byte[] download(String key) {
        return s3.getObjectAsBytes(b -> b.bucket(BUCKET).key(key)).asByteArray();
    }

    private static String execIn(GenericContainer<?> container, String... command)
            throws IOException, InterruptedException {
        ExecResult result = container.execInContainer(command);
        assertThat(result.getExitCode()).as(result.getStderr()).isZero();
        return result.getStdout().strip();
    }

    private static final class RaftVault {

        private final GenericContainer<?> container;
        private String unsealKey;
        private String rootToken;

        RaftVault(Network network, String alias) {
            container = new GenericContainer<>(VAULT_IMAGE)
                    .withCommand("server")
                    .withEnv("VAULT_LOCAL_CONFIG", VAULT_RAFT_CONFIG)
                    .withEnv("VAULT_ADDR", "http://127.0.0.1:8200")
                    .withCopyFileToContainer(MountableFile.forHostPath("deploy/vault"), "/deploy/vault")
                    .withNetwork(network)
                    .withNetworkAliases(alias)
                    .waitingFor(Wait.forLogMessage(".*Vault server started.*", 1));
        }

        void start() throws Exception {
            container.start();
            var init = execIn(container, "vault", "operator", "init", "-key-shares=1", "-key-threshold=1");
            unsealKey = find(init, "Unseal Key 1: (\\S+)");
            rootToken = find(init, "Initial Root Token: (\\S+)");
            unseal(unsealKey);
        }

        void unseal(String key) throws Exception {
            execIn(container, "vault", "operator", "unseal", key);
            var deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
            while (!container.execInContainer("env", "VAULT_TOKEN=" + rootToken,
                    "vault", "read", "-field=is_self", "sys/leader").getStdout().strip().equals("true")) {
                assertThat(System.nanoTime()).as("Vault became leader").isLessThan(deadline);
                Thread.sleep(200);
            }
        }

        void unsealWithKeysOf(RaftVault original) throws Exception {
            unsealKey = original.unsealKey;
            rootToken = original.rootToken;
            unseal(unsealKey);
        }

        void copy(byte[] content, String path) {
            container.copyFileToContainer(Transferable.of(content), path);
        }

        String exec(String... command) throws IOException, InterruptedException {
            var withToken = new String[command.length + 2];
            withToken[0] = "env";
            withToken[1] = "VAULT_TOKEN=" + rootToken;
            System.arraycopy(command, 0, withToken, 2, command.length);
            return execIn(container, withToken);
        }

        void stop() {
            container.stop();
        }

        private static String find(String text, String regex) {
            var matcher = Pattern.compile(regex).matcher(text);
            assertThat(matcher.find()).as(regex).isTrue();
            return matcher.group(1);
        }
    }
}
