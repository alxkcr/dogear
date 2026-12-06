package com.alexkuchar.dogear;

import java.nio.file.Path;
import java.time.Duration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.ImageFromDockerfile;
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

    public static void pauseElasticsearch() {
        ELASTICSEARCH.getDockerClient().pauseContainerCmd(ELASTICSEARCH.getContainerId()).exec();
    }

    public static void unpauseElasticsearch() {
        ELASTICSEARCH.getDockerClient().unpauseContainerCmd(ELASTICSEARCH.getContainerId()).exec();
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
    DynamicPropertyRegistrar mailpitProperties(Mailpit mailpit) {
        return registry -> {
            registry.add("spring.mail.host", mailpit::host);
            registry.add("spring.mail.port", mailpit::smtpPort);
        };
    }
}
