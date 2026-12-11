package com.alexkuchar.dogear;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MinIOContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    private static final int ELASTICSEARCH_PORT = 9200;

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.7-alpine");

    static final GenericContainer<?> MAILPIT = new GenericContainer<>("axllent/mailpit:v1.34.1")
            .withExposedPorts(Mailpit.SMTP_PORT, Mailpit.HTTP_PORT)
            .waitingFor(Wait.forHttp("/readyz").forPort(Mailpit.HTTP_PORT));

    static final GenericContainer<?> ELASTICSEARCH = new GenericContainer<>(
            new ImageFromDockerfile("dogear-elasticsearch:9.5.6", false)
                    .withDockerfile(Path.of("docker/elasticsearch/Dockerfile")))
            .withEnv("discovery.type", "single-node")
            .withEnv("xpack.security.enabled", "false")
            .withEnv("ES_JAVA_OPTS", "-Xms512m -Xmx512m")
            .withExposedPorts(ELASTICSEARCH_PORT)
            .waitingFor(Wait.forHttp("/_cluster/health?wait_for_status=yellow")
                    .forPort(ELASTICSEARCH_PORT)
                    .withStartupTimeout(Duration.ofMinutes(3)));

    private static final int REDIS_PORT = 6379;

    static final GenericContainer<?> REDIS = new GenericContainer<>("redis:8.12.2-alpine")
            .withCommand("redis-server", "--maxmemory", "64mb", "--maxmemory-policy", "allkeys-lru")
            .withExposedPorts(REDIS_PORT)
            .waitingFor(Wait.forLogMessage(".*Ready to accept connections.*", 1));

    public static final String SILO_IMAGE = "pgsty/silo:RELEASE.2026-11-12T00-00-00Z";
    public static final String COVERS_BUCKET = "dogear-covers";

    static final MinIOContainer SILO = new MinIOContainer(
            DockerImageName.parse(SILO_IMAGE).asCompatibleSubstituteFor("minio/minio"));

    public static void pauseElasticsearch() {
        ELASTICSEARCH.getDockerClient().pauseContainerCmd(ELASTICSEARCH.getContainerId()).exec();
    }

    public static void unpauseElasticsearch() {
        ELASTICSEARCH.getDockerClient().unpauseContainerCmd(ELASTICSEARCH.getContainerId()).exec();
    }

    public static void pauseRedis() {
        REDIS.getDockerClient().pauseContainerCmd(REDIS.getContainerId()).exec();
    }

    public static void unpauseRedisIfPaused() {
        var docker = REDIS.getDockerClient();
        if (Boolean.TRUE.equals(docker.inspectContainerCmd(REDIS.getContainerId()).exec().getState().getPaused())) {
            docker.unpauseContainerCmd(REDIS.getContainerId()).exec();
        }
    }

    @Bean(destroyMethod = "")
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return POSTGRES;
    }

    @Bean
    Mailpit mailpit() {
        MAILPIT.start();
        return new Mailpit(MAILPIT);
    }

    @Bean
    DynamicPropertyRegistrar elasticsearchProperties() {
        ELASTICSEARCH.start();
        return registry -> registry.add("spring.elasticsearch.uris",
                () -> "http://" + ELASTICSEARCH.getHost() + ":" + ELASTICSEARCH.getMappedPort(ELASTICSEARCH_PORT));
    }

    @Bean
    DynamicPropertyRegistrar redisProperties() {
        REDIS.start();
        return registry -> {
            registry.add("spring.data.redis.host", REDIS::getHost);
            registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(REDIS_PORT));
        };
    }

    @Bean
    DynamicPropertyRegistrar mailpitProperties(Mailpit mailpit) {
        return registry -> {
            registry.add("spring.mail.host", mailpit::host);
            registry.add("spring.mail.port", mailpit::smtpPort);
        };
    }

    @Bean
    DynamicPropertyRegistrar siloProperties() {
        return registry -> coverStorageProperties().forEach((name, value) -> registry.add(name, () -> value));
    }

    public static Map<String, String> coverStorageProperties() {
        SILO.start();
        return Map.of(
                "dogear.covers.storage.endpoint", SILO.getS3URL(),
                "dogear.covers.storage.bucket", COVERS_BUCKET,
                "dogear.covers.storage.access-key", SILO.getUserName(),
                "dogear.covers.storage.secret-key", SILO.getPassword(),
                "dogear.covers.storage.initialize-bucket", "true",
                "dogear.covers.public-base-url", SILO.getS3URL() + "/" + COVERS_BUCKET);
    }
}
