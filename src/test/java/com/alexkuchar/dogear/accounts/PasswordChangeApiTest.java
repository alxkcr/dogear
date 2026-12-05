package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.Mailpit;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

class PasswordChangeApiTest extends ApiTest {

    private static final String NEW_PASSWORD = "purple elephant marmalade";

    @Autowired
    private Mailpit mailpit;

    @Test
    void userCanChangeTheirPasswordBySupplyingTheCurrentOne() {
        var email = uniqueEmail();
        registerUser(email);
        var token = accessToken(email, PASSWORD);

        change(token, PASSWORD, NEW_PASSWORD).then().statusCode(204);

        login(email, PASSWORD).then().statusCode(401);
        login(email, NEW_PASSWORD).then().statusCode(200);
    }

    @Test
    void changeIsAnnouncedByEmail() {
        var email = uniqueEmail();
        registerUser(email);
        mailpit.awaitMessageTo(email);

        change(accessToken(email, PASSWORD), PASSWORD, NEW_PASSWORD).then().statusCode(204);

        var notice = mailpit.awaitMessagesTo(email, 2).getLast();
        assertThat(notice.subject()).isEqualTo("Your Dogear password was changed");
        assertThat(notice.text()).doesNotContain(NEW_PASSWORD);
    }

    @Test
    void wrongCurrentPasswordIsRejected() {
        var email = uniqueEmail();
        registerUser(email);
        var token = accessToken(email, PASSWORD);

        change(token, "not my password!", NEW_PASSWORD)
                .then().statusCode(400)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/wrong-current-password"));

        login(email, PASSWORD).then().statusCode(200);
    }

    @Test
    void changeRevokesAllRefreshTokens() {
        var email = uniqueEmail();
        registerUser(email);
        var firstDevice = refreshTokenFor(email);
        var secondDevice = refreshTokenFor(email);

        change(accessToken(email, PASSWORD), PASSWORD, NEW_PASSWORD).then().statusCode(204);

        refresh(firstDevice).then().statusCode(401);
        refresh(secondDevice).then().statusCode(401);
    }

    @Test
    void weakNewPasswordIsRejectedWithReason() {
        var email = uniqueEmail();
        registerUser(email);
        var token = accessToken(email, PASSWORD);

        change(token, PASSWORD, "password1234")
                .then().statusCode(400)
                .contentType("application/problem+json")
                .body("errors.find { it.field == 'newPassword' }.message", containsString("too common"));

        login(email, PASSWORD).then().statusCode(200);
    }

    @Test
    void weakPasswordErrorHasTheSameShapeAsRegistration() {
        var email = uniqueEmail();
        registerUser(email);

        var forChange = change(accessToken(email, PASSWORD), PASSWORD, "password1234")
                .then().statusCode(400).extract().jsonPath();
        var forRegistration = given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", uniqueEmail(), "password", "password1234", "displayName", "Ada"))
                .when().post("/api/v1/auth/register")
                .then().statusCode(400).extract().jsonPath();

        assertThat(forChange.getMap("$").keySet()).isEqualTo(forRegistration.getMap("$").keySet());
        for (var key : new String[] {"type", "title", "status", "detail"}) {
            assertThat(forChange.getString(key)).as(key).isEqualTo(forRegistration.getString(key));
        }
        assertThat(forChange.getString("errors[0].message")).isEqualTo(forRegistration.getString("errors[0].message"));
    }

    @Test
    void changeRetiresPendingResetLinks() {
        var email = uniqueEmail();
        registerUser(email);
        mailpit.awaitMessageTo(email);
        PasswordResetApiTest.requestReset(email).then().statusCode(202);
        var resetToken = PasswordResetApiTest.tokenIn(mailpit.awaitMessagesTo(email, 2).getLast());

        change(accessToken(email, PASSWORD), PASSWORD, NEW_PASSWORD).then().statusCode(204);

        PasswordResetApiTest.confirm(resetToken, "another fine passphrase")
                .then().statusCode(400)
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/invalid-reset-link"));
        login(email, NEW_PASSWORD).then().statusCode(200);
    }

    @Test
    void requiresAuthentication() {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("currentPassword", PASSWORD, "newPassword", NEW_PASSWORD))
                .when().put("/api/v1/me/password")
                .then().statusCode(401);
    }

    @Test
    void wrongCurrentPasswordAttemptsAreRateLimitedPerUser() {
        var email = uniqueEmail();
        registerUser(email);
        var token = accessToken(email, PASSWORD);
        for (var i = 0; i < AuthRateLimits.PASSWORD_CHANGE_PER_USER.attempts(); i++) {
            change(token, "not my password!", NEW_PASSWORD).then().statusCode(400);
        }

        change(token, PASSWORD, NEW_PASSWORD).then().statusCode(429)
                .header("Retry-After", notNullValue());
    }

    private static Response change(String accessToken, String currentPassword, String newPassword) {
        return given()
                .auth().oauth2(accessToken)
                .contentType(ContentType.JSON)
                .body(Map.of("currentPassword", currentPassword, "newPassword", newPassword))
                .when().put("/api/v1/me/password");
    }

    private static String refreshTokenFor(String email) {
        return login(email, PASSWORD).then().statusCode(200).extract().path("refreshToken");
    }

    private static Response refresh(String refreshToken) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("refreshToken", refreshToken))
                .when().post("/api/v1/auth/refresh");
    }

    private static Response login(String email, String password) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", password))
                .when().post("/api/v1/auth/login");
    }
}
