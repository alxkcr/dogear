package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.jdbc.core.simple.JdbcClient;

import static com.alexkuchar.dogear.accounts.AppInstances.port;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AdminBootstrapApiTest extends ApiTest {

    @Autowired
    private JdbcConnectionDetails database;

    @Autowired
    private JdbcClient jdbc;

    private AppInstances apps;

    @BeforeEach
    void setUpInstances() {
        apps = new AppInstances(database, jdbc);
    }

    @Test
    void doesNotCreateAnotherAdminWhenOneAlreadyExists() {
        var otherAdminEmail = uniqueEmail();

        try (var restarted = apps.start(apps.sharedDatabase(), admin(otherAdminEmail))) {
            login(port(restarted), otherAdminEmail).then().statusCode(401);
        }
    }

    @Test
    void refusesToPromoteAnExistingUserWhenNoAdminExists() {
        var freshDatabase = apps.freshDatabase();
        var email = uniqueEmail();
        try (var withoutAdmin = apps.start(freshDatabase, admin(""))) {
            register(port(withoutAdmin), email);
        }

        assertThatThrownBy(() -> apps.start(freshDatabase, admin(email), adminPassword()).close())
                .hasStackTraceContaining("dogear.admin.email belongs to an existing non-admin account");

        try (var withoutAdmin = apps.start(freshDatabase, admin(""))) {
            String userToken = login(port(withoutAdmin), email).then().statusCode(200).extract().path("accessToken");
            given().port(port(withoutAdmin)).auth().oauth2(userToken)
                    .when().get("/api/v1/admin/test/ping")
                    .then().statusCode(403);
        }
    }

    @Test
    void rejectsInvalidAdminConfigurationAtStartup() {
        assertThatThrownBy(() -> apps.start(apps.freshDatabase(),
                admin(uniqueEmail()), adminPassword(),
                "--dogear.admin.display-name=" + "x".repeat(51)).close())
                .hasStackTraceContaining("dogear.admin");
    }

    @Test
    void rejectsCommonAdminPasswordAtStartup() {
        assertThatThrownBy(() -> apps.start(apps.freshDatabase(),
                admin(uniqueEmail()), "--dogear.admin.password=qwerty123456").close())
                .hasStackTraceContaining("dogear.admin.password is too common");
    }

    private static String admin(String email) {
        return "--dogear.admin.email=" + email;
    }

    private static String adminPassword() {
        return "--dogear.admin.password=" + PASSWORD;
    }

    private static void register(int port, String email) {
        given().port(port)
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", PASSWORD, "displayName", "Ada"))
                .when().post("/api/v1/auth/register")
                .then().statusCode(200);
    }

    private static Response login(int port, String email) {
        return given().port(port)
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", PASSWORD))
                .when().post("/api/v1/auth/login");
    }
}
