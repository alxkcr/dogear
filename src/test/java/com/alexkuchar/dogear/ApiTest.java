package com.alexkuchar.dogear;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

import static io.restassured.RestAssured.given;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import({TestcontainersConfiguration.class, TestClockConfiguration.class, TestEndpoints.class})
public abstract class ApiTest {

    protected static final String PASSWORD = "correct horse battery";

    @LocalServerPort
    private int port;

    @Autowired
    private MutableClock clock;

    @Value("${dogear.admin.email}")
    private String adminEmail;

    @Value("${dogear.admin.password}")
    private String adminPassword;

    @BeforeEach
    void resetClockAndConfigureRestAssured() {
        clock.reset();
        RestAssured.port = port;
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    protected static String uniqueEmail() {
        return "reader-" + UUID.randomUUID() + "@example.com";
    }

    protected static String registerUser(String email) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", PASSWORD, "displayName", "Ada"))
                .when().post("/api/v1/auth/register")
                .then().statusCode(201)
                .extract().path("id");
    }

    protected static String accessToken(String email, String password) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", password))
                .when().post("/api/v1/auth/login")
                .then().statusCode(200)
                .extract().path("accessToken");
    }

    protected static String userAccessToken() {
        var email = uniqueEmail();
        registerUser(email);
        return accessToken(email, PASSWORD);
    }

    protected String adminAccessToken() {
        return accessToken(adminEmail, adminPassword);
    }
}
