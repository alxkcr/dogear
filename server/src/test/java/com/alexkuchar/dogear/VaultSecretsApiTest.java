package com.alexkuchar.dogear;

import java.io.IOException;
import java.security.KeyPair;
import java.util.ArrayList;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.containers.Container.ExecResult;
import org.testcontainers.utility.MountableFile;
import org.testcontainers.vault.VaultContainer;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VaultSecretsApiTest {

    private static final String ROOT_TOKEN = "dogear-test-root";

    private final VaultContainer<?> vault = new VaultContainer<>("hashicorp/vault:2.2.2")
            .withVaultToken(ROOT_TOKEN)
            .withEnv("VAULT_ADDR", "http://127.0.0.1:8200")
            .withEnv("VAULT_TOKEN", ROOT_TOKEN)
            .withCopyFileToContainer(MountableFile.forHostPath("deploy/vault"), "/deploy/vault");

    private final KeyPair signingKeys = TestJwtKeys.generate(2048);
    private final List<ConfigurableApplicationContext> apps = new CopyOnWriteArrayList<>();
    private String roleId;
    private String secretId;

    @BeforeEach
    void setUpVault() throws Exception {
        TestcontainersConfiguration.POSTGRES.start();
        vault.start();
        execInVault("sh", "/deploy/vault/setup-approle.sh");
        roleId = execInVault("vault", "read", "-field=role_id", "auth/approle/role/dogear/role-id");
        secretId = execInVault("vault", "write", "-f", "-field=secret_id", "auth/approle/role/dogear/secret-id");
        execInVault("vault", "kv", "put", "secret/dogear/app",
                "spring.datasource.username=" + TestcontainersConfiguration.POSTGRES.getUsername(),
                "spring.datasource.password=" + TestcontainersConfiguration.POSTGRES.getPassword(),
                "dogear.jwt.private-key=" + TestJwtKeys.privateKeyPem(signingKeys),
                "dogear.jwt.public-key=" + TestJwtKeys.publicKeyPem(signingKeys),
                "dogear.covers.storage.access-key=covers-access-key",
                "dogear.covers.storage.secret-key=covers-secret-key");
    }

    @AfterEach
    void stop() {
        apps.forEach(ConfigurableApplicationContext::close);
        vault.stop();
    }

    @Test
    void resolvesSecretsFromKeyValueStoreThroughAppRole() {
        var app = start();

        var environment = app.getEnvironment();
        assertThat(environment.getProperty("spring.datasource.username"))
                .isEqualTo(TestcontainersConfiguration.POSTGRES.getUsername());
        assertThat(environment.getProperty("dogear.jwt.public-key")).isEqualTo(TestJwtKeys.publicKeyPem(signingKeys));
    }

    @Test
    void reportsNotReadyWhileVaultIsSealed() throws Exception {
        var port = port(start());
        assertReadiness(port, 200);

        execInVault("vault", "operator", "seal");
        assertReadiness(port, 503);

        execInVault("vault", "operator", "unseal", unsealKey());
        assertReadiness(port, 200);
    }

    @Test
    void reportsNotReadyWhileVaultIsUnreachable() {
        var port = port(start());

        vault.stop();

        assertReadiness(port, 503);
    }

    @Test
    void waitsForVaultToBeUnsealedBeforeStarting() throws Exception {
        execInVault("vault", "operator", "seal");

        var starting = CompletableFuture.supplyAsync(() -> start());
        Thread.sleep(Duration.ofSeconds(3));
        assertThat(starting).isNotDone();

        execInVault("vault", "operator", "unseal", unsealKey());

        assertReadiness(port(starting.get(1, TimeUnit.MINUTES)), 200);
    }

    @Test
    void refusesToStartWhenVaultStaysSealedPastTheStartupTimeout() throws Exception {
        execInVault("vault", "operator", "seal");

        var startedAt = System.nanoTime();
        assertThatThrownBy(() -> start("--dogear.vault.startup-timeout=3s"))
                .hasStackTraceContaining("Vault is sealed");

        assertThat(Duration.ofNanos(System.nanoTime() - startedAt)).isBetween(Duration.ofSeconds(3), Duration.ofSeconds(30));
    }

    private static void assertReadiness(int port, int status) {
        given().port(port)
                .when().get("/actuator/health/readiness")
                .then().statusCode(status);
    }

    private static int port(ConfigurableApplicationContext app) {
        return Integer.parseInt(app.getEnvironment().getRequiredProperty("local.server.port"));
    }

    private String unsealKey() {
        var matcher = Pattern.compile("Unseal Key: (\\S+)").matcher(vault.getLogs());
        assertThat(matcher.find()).as("unseal key in Vault dev-mode log").isTrue();
        return matcher.group(1);
    }

    private ConfigurableApplicationContext start(String... overrides) {
        var args = new ArrayList<>(List.of(
                "--server.port=0",
                "--spring.profiles.active=prod",
                "--spring.cloud.vault.uri=" + vault.getHttpHostAddress(),
                "--VAULT_ROLE_ID=" + roleId,
                "--VAULT_SECRET_ID=" + secretId,
                "--spring.datasource.url=" + TestcontainersConfiguration.POSTGRES.getJdbcUrl()));
        args.addAll(List.of(overrides));
        var app = new SpringApplicationBuilder(DogearApplication.class).run(args.toArray(String[]::new));
        apps.add(app);
        return app;
    }

    private String execInVault(String... command) throws IOException, InterruptedException {
        ExecResult result = vault.execInContainer(command);
        assertThat(result.getExitCode()).as(result.getStderr()).isZero();
        return result.getStdout().strip();
    }
}
