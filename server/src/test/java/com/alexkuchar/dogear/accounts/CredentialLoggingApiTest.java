package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static com.alexkuchar.dogear.accounts.AppInstances.port;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class CredentialLoggingApiTest extends ApiTest {

    private static final String ADMIN_PASSWORD = "admin lighthouse keeper";
    private static final String USER_PASSWORD = "reader lantern orchard";
    private static final String WEAK_PASSWORD = "qwerty123456";
    private static final String WRONG_PASSWORD = "wrong lantern orchard";

    @Autowired
    private JdbcConnectionDetails database;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void neverLogsPasswordsHashesOrTokensEvenAtDebugLevel(CapturedOutput output) {
        var apps = new AppInstances(database, jdbc);
        var databaseUrl = apps.freshDatabase();
        var adminEmail = uniqueEmail();
        var userEmail = uniqueEmail();
        String adminToken;
        String userToken;
        try (var app = apps.start(databaseUrl,
                "--logging.level.org.springframework=DEBUG",
                "--logging.level.com.alexkuchar=DEBUG",
                "--dogear.admin.email=" + adminEmail,
                "--dogear.admin.password=" + ADMIN_PASSWORD)) {
            var port = port(app);
            register(port, userEmail, USER_PASSWORD).then().statusCode(200);
            register(port, userEmail, USER_PASSWORD).then().statusCode(200);
            register(port, uniqueEmail(), WEAK_PASSWORD).then().statusCode(400);
            login(port, userEmail, WRONG_PASSWORD).then().statusCode(401);
            userToken = login(port, userEmail, USER_PASSWORD).then().statusCode(200).extract().path("accessToken");
            adminToken = login(port, adminEmail, ADMIN_PASSWORD).then().statusCode(200).extract().path("accessToken");
            given().port(port).auth().oauth2(userToken)
                    .when().get("/api/v1/admin/test/ping")
                    .then().statusCode(403);
        }

        var logs = output.getAll();
        assertThat(logs).contains("Bootstrapped the first admin");
        assertThat(logs).doesNotContain(
                prefix(ADMIN_PASSWORD), prefix(USER_PASSWORD), prefix(WEAK_PASSWORD), prefix(WRONG_PASSWORD),
                prefix(userToken.split("\\.")[1]), prefix(userToken.split("\\.")[2]),
                prefix(adminToken.split("\\.")[1]), prefix(adminToken.split("\\.")[2]),
                prefix(hashOf(databaseUrl, userEmail).substring(7)), prefix(hashOf(databaseUrl, adminEmail).substring(7)));
    }

    private static String prefix(String secret) {
        return secret.substring(0, 8);
    }

    private String hashOf(String databaseUrl, String email) {
        return JdbcClient.create(new DriverManagerDataSource(
                        databaseUrl, database.getUsername(), database.getPassword()))
                .sql("SELECT password_hash FROM users WHERE email = ?")
                .param(email)
                .query(String.class)
                .single();
    }

    private static Response register(int port, String email, String password) {
        return given().port(port)
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", password, "displayName", "Ada"))
                .when().post("/api/v1/auth/register");
    }

    private static Response login(int port, String email, String password) {
        return given().port(port)
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", password))
                .when().post("/api/v1/auth/login");
    }
}
