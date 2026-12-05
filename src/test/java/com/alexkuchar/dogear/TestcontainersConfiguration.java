package com.alexkuchar.dogear;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.7-alpine");

    static final GenericContainer<?> MAILPIT = new GenericContainer<>("axllent/mailpit:v1.34.1")
            .withExposedPorts(Mailpit.SMTP_PORT, Mailpit.HTTP_PORT)
            .waitingFor(Wait.forHttp("/readyz").forPort(Mailpit.HTTP_PORT));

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
    DynamicPropertyRegistrar mailpitProperties(Mailpit mailpit) {
        return registry -> {
            registry.add("spring.mail.host", mailpit::host);
            registry.add("spring.mail.port", mailpit::smtpPort);
        };
    }
}
