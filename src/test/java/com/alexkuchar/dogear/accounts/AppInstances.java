package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.DogearApplication;
import com.alexkuchar.dogear.TestEndpoints;
import com.alexkuchar.dogear.TestcontainersConfiguration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;

final class AppInstances {

    private final JdbcConnectionDetails database;
    private final JdbcClient jdbc;

    AppInstances(JdbcConnectionDetails database, JdbcClient jdbc) {
        this.database = database;
        this.jdbc = jdbc;
    }

    String sharedDatabase() {
        return database.getJdbcUrl();
    }

    String freshDatabase() {
        var name = "instance_" + UUID.randomUUID().toString().replace("-", "");
        jdbc.sql("CREATE DATABASE " + name).update();
        return database.getJdbcUrl().replaceFirst("/[^/?]+(\\?|$)", "/" + name + "$1");
    }

    ConfigurableApplicationContext start(String jdbcUrl, String... overrides) {
        var args = new ArrayList<>(List.of(
                "--server.port=0",
                "--spring.datasource.url=" + jdbcUrl,
                "--spring.datasource.username=" + database.getUsername(),
                "--spring.datasource.password=" + database.getPassword()));
        TestcontainersConfiguration.coverStorageProperties().forEach((name, value) -> args.add("--" + name + "=" + value));
        args.addAll(List.of(overrides));
        return new SpringApplicationBuilder(DogearApplication.class, TestEndpoints.class)
                .run(args.toArray(String[]::new));
    }

    static int port(ConfigurableApplicationContext context) {
        return Integer.parseInt(context.getEnvironment().getRequiredProperty("local.server.port"));
    }
}
