package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.notNullValue;

class LoginApiTest extends ApiTest {

    @Autowired
    private JdbcClient jdbc;

    @Test
    void returnsSignedAccessTokenValidForFifteenMinutes() {
        var email = uniqueEmail();
        registerUser(email);

        var accessToken = login(email, PASSWORD)
                .then().statusCode(200)
                .body("tokenType", equalTo("Bearer"))
                .body("expiresIn", equalTo(900))
                .body("accessToken", notNullValue())
                .extract().path("accessToken").toString();

        var header = decode(accessToken, 0);
        var claims = decode(accessToken, 1);
        assertThat(header.getString("alg")).isEqualTo("RS256");
        assertThat(header.getString("kid")).isNotBlank();
        assertThat(claims.getString("iss")).isEqualTo("dogear");
        assertThat(claims.getString("aud")).contains("dogear-api");
        assertThat(UUID.fromString(claims.getString("sub"))).isEqualTo(userIdOf(email));
        assertThat(claims.getList("roles", String.class)).containsExactly("USER");
        assertThat(claims.getLong("exp") - claims.getLong("iat")).isEqualTo(900);
    }

    @Test
    void acceptsEmailInAnyCase() {
        var email = uniqueEmail();
        registerUser(email);

        login(email.toUpperCase(Locale.ROOT), PASSWORD).then().statusCode(200);
    }

    @Test
    void wrongPasswordAndUnknownEmailAreIndistinguishable() {
        var email = uniqueEmail();
        registerUser(email);

        var wrongPassword = login(email, "wrong password!!").then().statusCode(401)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/invalid-credentials"))
                .extract().jsonPath();
        var unknownEmail = login(uniqueEmail(), PASSWORD).then().statusCode(401)
                .contentType("application/problem+json")
                .extract().jsonPath();

        assertThat(unknownEmail.getString("type")).isEqualTo(wrongPassword.getString("type"));
        assertThat(unknownEmail.getString("title")).isEqualTo(wrongPassword.getString("title"));
        assertThat(unknownEmail.getString("detail")).isEqualTo(wrongPassword.getString("detail"));
    }

    @Test
    void passwordLongerThanBcryptCanHashIsInvalidCredentials() {
        var email = uniqueEmail();
        registerUser(email);

        login(email, "x".repeat(100)).then().statusCode(401)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/invalid-credentials"));
    }

    @Test
    void rejectsLoginWithoutCredentials() {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of())
                .when().post("/api/v1/auth/login")
                .then().statusCode(400)
                .contentType("application/problem+json")
                .body("errors.field", hasItems("email", "password"));
    }

    private static Response login(String email, String password) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", password))
                .when().post("/api/v1/auth/login");
    }

    private static JsonPath decode(String jwt, int part) {
        var json = new String(Base64.getUrlDecoder().decode(jwt.split("\\.")[part]), StandardCharsets.UTF_8);
        return JsonPath.from(json);
    }

    private UUID userIdOf(String email) {
        return jdbc.sql("SELECT id FROM users WHERE email = ?").param(email).query(UUID.class).single();
    }
}
