package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.Mailpit;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import static com.alexkuchar.dogear.accounts.GoogleSignInApiTest.userIdBehind;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;

class AppleNotificationsApiTest extends ApiTest {

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private Mailpit mailpit;

    @BeforeEach
    void resetApple() {
        AppleIdServer.reset();
    }

    @Test
    void consentRevokedSignsTheUserOutButKeepsTheAccountForTheNextAppleSignIn() {
        var apple = AppleIdServer.idToken();
        var tokens = signIn(apple);

        notify(AppleIdServer.notification("consent-revoked", apple.subject()).sign()).then().statusCode(200);

        refresh(tokens.getString("refreshToken")).then().statusCode(401);
        assertThat(jdbc.sql("SELECT provider_refresh_token IS NULL FROM linked_identities WHERE subject = ?")
                .param(apple.subject()).query(Boolean.class).single()).isTrue();
        assertThat(userIdBehind(AppleSignInApiTest.accessTokenFor(apple)))
                .isEqualTo(userIdBehind(tokens.getString("accessToken")));
    }

    @Test
    void appleAccountDeletionDeletesAnAccountWithNoOtherWayToSignIn() {
        var apple = AppleIdServer.idToken();
        var accessToken = signIn(apple).getString("accessToken");

        notify(AppleIdServer.notification("account-delete", apple.subject()).sign()).then().statusCode(200);

        given().auth().oauth2(accessToken).when().get("/api/v1/me").then().statusCode(401);
        assertThat(AppleIdServer.revocationRequests()).isEmpty();
    }

    @Test
    void appleAccountDeletionOnlyUnlinksAppleFromAnAccountWithAPassword() {
        var email = uniqueEmail();
        registerUser(email);
        var accessToken = accessToken(email, PASSWORD);
        var apple = AppleIdServer.idToken();
        given().auth().oauth2(accessToken).contentType(ContentType.JSON)
                .body(Map.of("idToken", apple.sign(), "authorizationCode", AppleIdServer.grantFor(apple).code()))
                .when().post("/api/v1/me/identities/apple")
                .then().statusCode(201);

        notify(AppleIdServer.notification("account-deleted", apple.subject()).sign()).then().statusCode(200);

        given().auth().oauth2(accessToken(email, PASSWORD)).when().get("/api/v1/me/identities")
                .then().statusCode(200).body("$", empty());
    }

    @Test
    void disabledEmailForwardingStopsMailToTheRelayAddressUntilItIsEnabledAgain() {
        var apple = AppleIdServer.idToken();
        signIn(apple);

        notify(AppleIdServer.notification("email-disabled", apple.subject()).email(apple.email()).sign())
                .then().statusCode(200);
        requestPasswordReset(apple.email());
        await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(mailpit.messagesTo(apple.email())).isEmpty());

        notify(AppleIdServer.notification("email-enabled", apple.subject()).email(apple.email()).eventsAsObject()
                .sign()).then().statusCode(200);
        requestPasswordReset(apple.email());

        assertThat(mailpit.awaitMessageTo(apple.email()).subject()).isEqualTo("Reset your Dogear password");
    }

    @Test
    void notificationsForUnknownAppleUsersAreAcknowledged() {
        notify(AppleIdServer.notification("account-delete", "000000.unknown.0000").sign()).then().statusCode(200);
    }

    @Test
    void rejectsPayloadsAppleDidNotSignForDogear() {
        assertInvalid(AppleIdServer.notification("account-delete", "000000.forged.0000")
                .signedBy(GoogleJwksServer.generateKey()).sign());
        assertInvalid(AppleIdServer.notification("account-delete", "000000.forged.0000")
                .audience("com.example.other").sign());
        assertInvalid("not-a-jws");
        given().contentType(ContentType.JSON).body(Map.of())
                .when().post("/api/v1/auth/apple/notifications")
                .then().statusCode(400);
    }

    private static void assertInvalid(String payload) {
        notify(payload).then().statusCode(400)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/invalid-apple-notification"));
    }

    private static JsonPath signIn(AppleIdServer.IdToken apple) {
        return AppleSignInApiTest.signIn(apple.sign(), AppleIdServer.grantFor(apple).code())
                .then().statusCode(200).extract().jsonPath();
    }

    private static Response notify(String payload) {
        return given().contentType(ContentType.JSON)
                .body(Map.of("payload", payload))
                .when().post("/api/v1/auth/apple/notifications");
    }

    private static Response refresh(String refreshToken) {
        return given().contentType(ContentType.JSON)
                .body(Map.of("refreshToken", refreshToken))
                .when().post("/api/v1/auth/refresh");
    }

    private static void requestPasswordReset(String email) {
        given().contentType(ContentType.JSON)
                .body(Map.of("email", email))
                .when().post("/api/v1/auth/password-reset")
                .then().statusCode(202);
    }
}
