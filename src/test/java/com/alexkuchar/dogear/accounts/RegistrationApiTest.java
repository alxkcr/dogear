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
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

class RegistrationApiTest extends ApiTest {

    private static final String GENERIC_MESSAGE =
            "If the email can be used, the account is ready. Check your inbox.";

    @Autowired
    private JdbcClient jdbc;

    @Test
    void registersUserWhoCanThenLogIn() {
        var email = uniqueEmail();

        register(email, PASSWORD)
                .then().statusCode(200)
                .body("message", equalTo(GENERIC_MESSAGE));

        accessToken(email, PASSWORD);
    }

    @Test
    void duplicateEmailGetsTheSameResponseAsANewEmail() {
        var email = uniqueEmail();
        var first = register(email, PASSWORD);
        var duplicate = register(email.toUpperCase(Locale.ROOT), "another long passphrase");

        assertThat(duplicate.statusCode()).isEqualTo(first.statusCode()).isEqualTo(200);
        assertThat(duplicate.contentType()).isEqualTo(first.contentType());
        assertThat(duplicate.body().asString()).isEqualTo(first.body().asString());
        assertThat(duplicate.headers().hasHeaderWithName("Location")).isFalse();
        assertThat(duplicate.body().asString()).doesNotContainIgnoringCase(email);
    }

    @Test
    void duplicateRegistrationLeavesTheExistingAccountUntouched() {
        var email = uniqueEmail();
        register(email, PASSWORD).then().statusCode(200);

        register(email, "another long passphrase").then().statusCode(200);

        assertThat(jdbc.sql("SELECT count(*) FROM users WHERE email = ?").param(email).query(Long.class).single())
                .isEqualTo(1);
        accessToken(email, PASSWORD);
        login(email, "another long passphrase").then().statusCode(401);
    }

    @Test
    void rejectsMalformedEmail() {
        register("not-an-email", PASSWORD)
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
        register(uniqueEmail(), password)
                .then().statusCode(400)
                .contentType("application/problem+json")
                .body("errors.find { it.field == 'password' }.message", containsString(reason));
    }

    @Test
    void rejectsPasswordLongerThanBcryptCanHash() {
        register(uniqueEmail(), "ü".repeat(37))
                .then().statusCode(400)
                .body("errors.find { it.field == 'password' }.message", containsString("at most 72 bytes"));
    }

    @Test
    void storesPasswordAsBcryptHash() {
        var email = uniqueEmail();
        register(email, PASSWORD).then().statusCode(200);

        var storedHash = jdbc.sql("SELECT password_hash FROM users WHERE email = ?")
                .param(email)
                .query(String.class)
                .single();

        assertThat(storedHash).startsWith("$2a$10$").doesNotContain(PASSWORD);
        assertThat(new BCryptPasswordEncoder().matches(PASSWORD, storedHash)).isTrue();
    }

    private static Response register(String email, String password) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", password, "displayName", "Ada"))
                .when().post("/api/v1/auth/register");
    }

    private static Response login(String email, String password) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", password))
                .when().post("/api/v1/auth/login");
    }
}
