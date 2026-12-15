package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.Mailpit;
import com.alexkuchar.dogear.MutableClock;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.time.Duration;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

class PasswordResetApiTest extends ApiTest {

    private static final String NEW_PASSWORD = "purple elephant marmalade";
    private static final Pattern RESET_LINK = Pattern.compile("https://dogear\\.test/reset-password\\?token=(\\S+)");

    @Autowired
    private Mailpit mailpit;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private MutableClock clock;

    @Test
    void resetEmailLinkSetsANewPassword() {
        var email = registeredUserWithVerificationMail();

        requestReset(email).then().statusCode(202);
        var message = resetMailTo(email);

        assertThat(message.from()).isEqualTo("noreply@usedogear.com");
        assertThat(message.subject()).isEqualTo("Reset your Dogear password");
        assertThat(message.text()).contains("on the device where the Dogear app is installed");

        confirm(tokenIn(message), NEW_PASSWORD).then().statusCode(200);

        login(email, PASSWORD).then().statusCode(401);
        login(email, NEW_PASSWORD).then().statusCode(200);
        assertThat(mailpit.awaitMessagesTo(email, 3).getLast().subject())
                .isEqualTo("Your Dogear password was changed");
    }

    @Test
    void responseIsTheSameForKnownAndUnknownEmails() {
        var known = registeredUserWithVerificationMail();
        var unknown = uniqueEmail();

        var forKnown = requestReset(known);
        var forUnknown = requestReset(unknown);

        assertThat(forKnown.statusCode()).isEqualTo(forUnknown.statusCode()).isEqualTo(202);
        assertThat(forKnown.contentType()).isEqualTo(forUnknown.contentType());
        assertThat(forKnown.body().asString()).isEqualTo(forUnknown.body().asString());
        resetMailTo(known);
        await().during(Duration.ofSeconds(1)).atMost(Duration.ofSeconds(3))
                .untilAsserted(() -> assertThat(mailpit.messagesTo(unknown)).isEmpty());
    }

    @Test
    void linkWorksOnlyOnce() {
        var email = registeredUserWithVerificationMail();
        requestReset(email);
        var token = tokenIn(resetMailTo(email));
        confirm(token, NEW_PASSWORD).then().statusCode(200);

        assertInvalidLink(confirm(token, "another fine passphrase"));
        login(email, NEW_PASSWORD).then().statusCode(200);
    }

    @Test
    void newerLinkRetiresTheOlderOne() {
        var email = registeredUserWithVerificationMail();
        requestReset(email);
        var first = tokenIn(resetMailTo(email));
        requestReset(email);
        var second = tokenIn(mailpit.awaitMessagesTo(email, 3).getLast());

        assertInvalidLink(confirm(first, NEW_PASSWORD));
        confirm(second, NEW_PASSWORD).then().statusCode(200);
    }

    @Test
    void linkIsAcceptedJustBeforeTwentyFourHours() {
        var email = registeredUserWithVerificationMail();
        requestReset(email);
        var token = tokenIn(resetMailTo(email));

        clock.advance(Duration.ofHours(24).minusSeconds(5));

        confirm(token, NEW_PASSWORD).then().statusCode(200);
    }

    @Test
    void linkExpiresAfterTwentyFourHours() {
        var email = registeredUserWithVerificationMail();
        requestReset(email);
        var token = tokenIn(resetMailTo(email));

        clock.advance(Duration.ofHours(24).plusSeconds(1));

        assertInvalidLink(confirm(token, NEW_PASSWORD));
        login(email, PASSWORD).then().statusCode(200);
    }

    @Test
    void rejectsUnknownToken() {
        assertInvalidLink(confirm("not-a-real-token", NEW_PASSWORD));
    }

    @Test
    void storesOnlyAHashOfTheToken() {
        var email = registeredUserWithVerificationMail();
        requestReset(email);
        var token = tokenIn(resetMailTo(email));

        var stored = jdbc.sql("""
                        SELECT t.token_hash FROM password_reset_tokens t JOIN users u ON u.id = t.user_id
                        WHERE u.email = ?""")
                .param(email).query(String.class).single();

        assertThat(token).hasSizeGreaterThanOrEqualTo(43);
        assertThat(stored).isNotEqualTo(token).doesNotContain(token).hasSize(64);
    }

    @Test
    void resetRevokesAllRefreshTokens() {
        var email = registeredUserWithVerificationMail();
        var firstDevice = refreshTokenFor(email, PASSWORD);
        var secondDevice = refreshTokenFor(email, PASSWORD);
        requestReset(email);

        confirm(tokenIn(resetMailTo(email)), NEW_PASSWORD).then().statusCode(200);

        refresh(firstDevice).then().statusCode(401);
        refresh(secondDevice).then().statusCode(401);
    }

    @Test
    void weakNewPasswordIsRejectedWithReasonAndKeepsTheLinkUsable() {
        var email = registeredUserWithVerificationMail();
        requestReset(email);
        var token = tokenIn(resetMailTo(email));

        confirm(token, "password1234")
                .then().statusCode(400)
                .contentType("application/problem+json")
                .body("errors.find { it.field == 'newPassword' }.message", containsString("too common"));
        confirm(token, email.substring(0, email.indexOf('@')) + "-secret")
                .then().statusCode(400)
                .body("errors.find { it.field == 'newPassword' }.message", containsString("email address"));

        confirm(token, NEW_PASSWORD).then().statusCode(200);
        login(email, PASSWORD).then().statusCode(401);
    }

    @Test
    void rejectsMalformedEmail() {
        requestReset("not-an-email")
                .then().statusCode(400)
                .contentType("application/problem+json")
                .body("errors.field", hasItem("email"));
    }

    private String registeredUserWithVerificationMail() {
        var email = uniqueEmail();
        registerUser(email);
        mailpit.awaitMessageTo(email);
        return email;
    }

    private Mailpit.Message resetMailTo(String email) {
        return mailpit.awaitMessagesTo(email, 2).getLast();
    }

    private static void assertInvalidLink(Response response) {
        response.then().statusCode(400)
                .contentType("application/problem+json")
                .body("type", equalTo("https://api.usedogear.com/problems/invalid-reset-link"));
    }

    private static String refreshTokenFor(String email, String password) {
        return login(email, password).then().statusCode(200).extract().path("refreshToken");
    }

    private static Response refresh(String refreshToken) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("refreshToken", refreshToken))
                .when().post("/api/v1/auth/refresh");
    }

    static String tokenIn(Mailpit.Message message) {
        var matcher = RESET_LINK.matcher(message.text());
        assertThat(matcher.find()).as("reset link in %s", message.text()).isTrue();
        return matcher.group(1);
    }

    static Response requestReset(String email) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", email))
                .when().post("/api/v1/auth/password-reset");
    }

    static Response confirm(String token, String newPassword) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("token", token, "newPassword", newPassword))
                .when().post("/api/v1/auth/password-reset/confirm");
    }

    private static Response login(String email, String password) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", password))
                .when().post("/api/v1/auth/login");
    }
}
