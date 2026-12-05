package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.DogearApplication;
import com.alexkuchar.dogear.TestEndpoints;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AdminBootstrapApiTest extends ApiTest {

    @Autowired
    private JdbcConnectionDetails database;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void doesNotCreateAnotherAdminWhenOneAlreadyExists() {
        var otherAdminEmail = uniqueEmail();

        try (var restarted = start(database.getJdbcUrl(), "--dogear.admin.email=" + otherAdminEmail)) {
            login(port(restarted), otherAdminEmail).then().statusCode(401);
        }
    }

    @Test
    void refusesToPromoteAnExistingUserWhenNoAdminExists() {
        var freshDatabase = createDatabase();
        var email = uniqueEmail();
        try (var withoutAdmin = start(freshDatabase, "--dogear.admin.email=")) {
            register(port(withoutAdmin), email);
        }

        assertThatThrownBy(() -> start(freshDatabase, "--dogear.admin.email=" + email).close())
                .hasStackTraceContaining("dogear.admin.email belongs to an existing non-admin account");

        try (var withoutAdmin = start(freshDatabase, "--dogear.admin.email=")) {
            String userToken = login(port(withoutAdmin), email).then().statusCode(200).extract().path("accessToken");
            given().port(port(withoutAdmin)).auth().oauth2(userToken)
                    .when().get("/api/v1/admin/test/ping")
                    .then().statusCode(403);
        }
    }

    @Test
    void rejectsInvalidAdminConfigurationAtStartup() {
        var freshDatabase = createDatabase();

        assertThatThrownBy(() -> start(freshDatabase,
                "--dogear.admin.email=" + uniqueEmail(),
                "--dogear.admin.display-name=" + "x".repeat(51)).close())
                .hasStackTraceContaining("dogear.admin");
    }

    private String createDatabase() {
        var name = "bootstrap_" + UUID.randomUUID().toString().replace("-", "");
        jdbc.sql("CREATE DATABASE " + name).update();
        return database.getJdbcUrl().replaceFirst("/[^/?]+(\\?|$)", "/" + name + "$1");
    }

    private ConfigurableApplicationContext start(String jdbcUrl, String... overrides) {
        var args = new ArrayList<>(List.of(
                "--server.port=0",
                "--spring.datasource.url=" + jdbcUrl,
                "--spring.datasource.username=" + database.getUsername(),
                "--spring.datasource.password=" + database.getPassword(),
                "--dogear.admin.password=" + PASSWORD));
        args.addAll(List.of(overrides));
        return new SpringApplicationBuilder(DogearApplication.class, TestEndpoints.class)
                .run(args.toArray(String[]::new));
    }

    private static int port(ConfigurableApplicationContext context) {
        return Integer.parseInt(context.getEnvironment().getRequiredProperty("local.server.port"));
    }

    private static void register(int port, String email) {
        given().port(port)
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", PASSWORD, "displayName", "Ada"))
                .when().post("/api/v1/auth/register")
                .then().statusCode(201);
    }

    private static Response login(int port, String email) {
        return given().port(port)
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", PASSWORD))
                .when().post("/api/v1/auth/login");
    }
}
