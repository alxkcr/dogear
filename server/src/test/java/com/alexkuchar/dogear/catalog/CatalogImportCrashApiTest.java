package com.alexkuchar.dogear.catalog;

import com.alexkuchar.dogear.DogearApplication;
import com.alexkuchar.dogear.TestcontainersConfiguration;
import io.restassured.RestAssured;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static com.alexkuchar.dogear.catalog.OpenLibraryDumpServer.EDITIONS;
import static com.alexkuchar.dogear.catalog.OpenLibraryDumpServer.SERVER;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

class CatalogImportCrashApiTest extends CatalogApiTest {

    private static final Duration EDITIONS_DELAY = Duration.ofSeconds(5);

    @Autowired
    private JdbcConnectionDetails database;

    @Autowired
    private JdbcClient jdbc;

    @Value("${dogear.admin.email}")
    private String adminEmail;

    @Value("${dogear.admin.password}")
    private String adminPassword;

    @Test
    void importInterruptedByAShutdownResumesAfterTheNextStart() {
        var url = freshDatabase();
        var executionId = shutDownDuringEditionsImport(url);
        OpenLibraryDumpServer.serve(SERVER, EDITIONS);

        try (var restarted = start(url)) {
            useInstance(restarted);
            var admin = accessToken(adminEmail, adminPassword);
            assertThat(jobStatus(admin, executionId).getString("status")).isEqualTo("FAILED");

            var resumed = given().auth().oauth2(admin)
                    .when().post("/api/v1/admin/catalog-import")
                    .then().statusCode(202)
                    .extract().jsonPath().getLong("id");

            var status = awaitJob(admin, resumed);
            assertThat(status.getString("status")).isEqualTo("COMPLETED");
            assertThat(status.getList("steps.name")).containsExactly("importEditions");
        }
    }

    @Test
    void importLeftInAnUnknownStateByAShutdownResumesAfterTheNextStart() {
        var url = freshDatabase();
        var executionId = shutDownDuringEditionsImport(url);
        JdbcClient.create(new DriverManagerDataSource(url, database.getUsername(), database.getPassword()))
                .sql("UPDATE batch_job_execution SET status = 'UNKNOWN', end_time = now() WHERE job_execution_id = ?")
                .param(executionId)
                .update();
        OpenLibraryDumpServer.serve(SERVER, EDITIONS);

        try (var restarted = start(url)) {
            useInstance(restarted);
            var admin = accessToken(adminEmail, adminPassword);
            assertThat(jobStatus(admin, executionId).getString("status")).isEqualTo("FAILED");

            var resumed = given().auth().oauth2(admin)
                    .when().post("/api/v1/admin/catalog-import")
                    .then().statusCode(202)
                    .extract().jsonPath().getLong("id");

            assertThat(awaitJob(admin, resumed).getString("status")).isEqualTo("COMPLETED");
        }
    }

    @Test
    void noImportWorkContinuesAfterShutdown() throws InterruptedException {
        shutDownDuringEditionsImport(freshDatabase());
        var uncaught = new CopyOnWriteArrayList<Throwable>();
        var previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, failure) -> uncaught.add(failure));
        try {
            Thread.sleep(EDITIONS_DELAY.plusSeconds(1));
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(previous);
        }

        assertThat(uncaught).isEmpty();
    }

    private long shutDownDuringEditionsImport(String url) {
        OpenLibraryDumpServer.delayDownload(SERVER, EDITIONS, (int) EDITIONS_DELAY.toMillis());
        try (var instance = start(url)) {
            useInstance(instance);
            var admin = accessToken(adminEmail, adminPassword);
            var executionId = startImport(admin);
            await().atMost(Duration.ofSeconds(30)).until(() -> "STARTED".equals(
                    jobStatus(admin, executionId).getString("steps.find { it.name == 'importEditions' }.status")));
            return executionId;
        }
    }

    private String freshDatabase() {
        var name = "catalog_" + UUID.randomUUID().toString().replace("-", "");
        jdbc.sql("CREATE DATABASE " + name).update();
        return database.getJdbcUrl().replaceFirst("/[^/?]+(\\?|$)", "/" + name + "$1");
    }

    private ConfigurableApplicationContext start(String jdbcUrl) {
        var args = new HashMap<>(TestcontainersConfiguration.coverStorageProperties());
        args.putAll(Map.of(
                "server.port", "0",
                "spring.datasource.url", jdbcUrl,
                "spring.datasource.username", database.getUsername(),
                "spring.datasource.password", database.getPassword(),
                "dogear.catalog.import.dump-base-url", SERVER.baseUrl() + "/data/"));
        return new SpringApplicationBuilder(DogearApplication.class)
                .run(args.entrySet().stream().map(e -> "--" + e.getKey() + "=" + e.getValue()).toArray(String[]::new));
    }

    private static void useInstance(ConfigurableApplicationContext context) {
        RestAssured.port = Integer.parseInt(context.getEnvironment().getRequiredProperty("local.server.port"));
    }
}
