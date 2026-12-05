package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

class RegistrationApiTest extends ApiTest {

    @Autowired
    private JdbcClient jdbc;

    @Test
    void registersUserWithEmailPasswordAndDisplayName() {
        var email = uniqueEmail();

        given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", "correct horse battery", "displayName", "Ada"))
                .when().post("/api/v1/auth/register")
                .then().statusCode(201)
                .body("id", notNullValue())
                .body("email", equalTo(email))
                .body("displayName", equalTo("Ada"))
                .body("$", not(hasKey("password")))
                .body("$", not(hasKey("passwordHash")));
    }

    @Test
    void rejectsMalformedEmail() {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", "not-an-email", "password", "correct horse battery", "displayName", "Ada"))
                .when().post("/api/v1/auth/register")
                .then().statusCode(400)
                .contentType("application/problem+json")
                .body("status", equalTo(400))
                .body("errors.field", hasItem("email"));
    }

    @ParameterizedTest
    @CsvSource({
            "'', at least 12 characters",
            "short-pass1, at least 12 characters",
            "'             ', only whitespace"
    })
    void rejectsWeakPasswordWithReason(String password, String reason) {
        registerWithPassword(password)
                .then().statusCode(400)
                .contentType("application/problem+json")
                .body("errors.find { it.field == 'password' }.message", containsString(reason));
    }

    @Test
    void rejectsPasswordLongerThanBcryptCanHash() {
        registerWithPassword("ü".repeat(37))
                .then().statusCode(400)
                .body("errors.find { it.field == 'password' }.message", containsString("at most 72 bytes"));
    }

    @Test
    void duplicateEmailYieldsConflictThatDoesNotRevealTheAccount() {
        var email = uniqueEmail();
        register(email).then().statusCode(201);

        register(email.toUpperCase(Locale.ROOT))
                .then().statusCode(409)
                .contentType("application/problem+json")
                .body("status", equalTo(409))
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/registration-conflict"))
                .body("detail", equalTo("Registration could not be completed with the submitted details."))
                .body(not(containsStringIgnoringCase(email)));
    }

    @Test
    void storesPasswordAsBcryptHash() {
        var email = uniqueEmail();
        register(email).then().statusCode(201);

        var storedHash = jdbc.sql("SELECT password_hash FROM users WHERE email = ?")
                .param(email)
                .query(String.class)
                .single();

        assertThat(storedHash).startsWith("$2a$10$").doesNotContain("correct horse battery");
        assertThat(new BCryptPasswordEncoder().matches("correct horse battery", storedHash)).isTrue();
    }

    private static Response register(String email) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", "correct horse battery", "displayName", "Ada"))
                .when().post("/api/v1/auth/register");
    }

    private static Response registerWithPassword(String password) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", uniqueEmail(), "password", password, "displayName", "Ada"))
                .when().post("/api/v1/auth/register");
    }
}
