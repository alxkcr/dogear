package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.Mailpit;
import com.alexkuchar.dogear.MutableClock;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static com.alexkuchar.dogear.accounts.GoogleIdentityProvider.idToken;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

class GoogleSignInApiTest extends ApiTest {

    @Autowired
    private Mailpit mailpit;

    @Autowired
    private MutableClock clock;

    @BeforeEach
    void serveGoogleKeys() {
        GoogleIdentityProvider.serveKeys();
    }

    @Test
    void newGoogleUserGetsTokenPairForNewAccount() {
        var token = idToken();

        var accessToken = signIn(token.sign()).then().statusCode(200)
                .body("tokenType", equalTo("Bearer"))
                .body("expiresIn", equalTo(900))
                .body("refreshToken", notNullValue())
                .extract().path("accessToken").toString();

        assertThat(userIdBehind(accessToken)).isNotBlank();
    }

    @Test
    void returningGoogleUserSignsIntoSameAccountEvenAfterChangingEmail() {
        var first = idToken();
        var firstUserId = userIdBehind(accessTokenFor(first.sign()));

        var later = idToken().subject(first.subject()).email("renamed-" + first.email());

        assertThat(userIdBehind(accessTokenFor(later.sign()))).isEqualTo(firstUserId);
    }

    @Test
    void verifiedGoogleEmailLinksToVerifiedPasswordAccountAndKeepsThePassword() {
        var email = uniqueEmail();
        registerUser(email);
        EmailVerificationApiTest.follow(EmailVerificationApiTest.linkIn(mailpit.awaitMessageTo(email)))
                .then().statusCode(200);
        var passwordUserId = userIdBehind(accessToken(email, PASSWORD));

        var googleUserId = userIdBehind(accessTokenFor(idToken().email(email).sign()));

        assertThat(googleUserId).isEqualTo(passwordUserId);
        assertThat(userIdBehind(accessToken(email, PASSWORD))).isEqualTo(passwordUserId);
    }

    @Test
    void verifiedGoogleEmailTakesOverUnverifiedPasswordAccountFromWhoeverRegisteredIt() {
        var email = uniqueEmail();
        registerUser(email);
        var squatter = given().contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", PASSWORD))
                .when().post("/api/v1/auth/login")
                .then().statusCode(200).extract().jsonPath();
        var squatterUserId = userIdBehind(squatter.getString("accessToken"));

        var googleUserId = userIdBehind(accessTokenFor(idToken().email(email).sign()));

        assertThat(googleUserId).isEqualTo(squatterUserId);
        given().contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", PASSWORD))
                .when().post("/api/v1/auth/login")
                .then().statusCode(401);
        given().contentType(ContentType.JSON)
                .body(Map.of("refreshToken", squatter.getString("refreshToken")))
                .when().post("/api/v1/auth/refresh")
                .then().statusCode(401);
    }

    @Test
    void newAccountGetsADisplayNameEvenWhenGoogleSendsNoneOrAnOverlongOne() {
        signIn(idToken().name(null).sign()).then().statusCode(200);
        signIn(idToken().name("  ").sign()).then().statusCode(200);
        signIn(idToken().name("N".repeat(80)).sign()).then().statusCode(200);
    }

    @Test
    void acceptsEveryConfiguredClientIdAndBothGoogleIssuers() {
        signIn(idToken().audience(GoogleIdentityProvider.OTHER_CLIENT_ID).sign()).then().statusCode(200);
        signIn(idToken().issuer("accounts.google.com").sign()).then().statusCode(200);
    }

    @Test
    void rejectsTokenForAnotherClient() {
        assertInvalidIdToken(signIn(idToken().audience("someone-else.apps.googleusercontent.com").sign()));
    }

    @Test
    void rejectsTokenFromAnotherIssuer() {
        assertInvalidIdToken(signIn(idToken().issuer("https://evil.example.com").sign()));
    }

    @Test
    void rejectsTokenSignedWithAKeyGoogleDoesNotPublish() {
        assertInvalidIdToken(signIn(idToken().signedBy(GoogleIdentityProvider.generateKey()).sign()));
    }

    @Test
    void rejectsExpiredToken() {
        var token = idToken().sign();
        clock.advance(Duration.ofHours(2));

        assertInvalidIdToken(signIn(token));
    }

    @Test
    void rejectsMalformedToken() {
        assertInvalidIdToken(signIn("not-a-jwt"));
    }

    @Test
    void signInIsLimitedPerClientAddress() {
        var ip = uniqueIp();
        for (var i = 0; i < AuthRateLimits.SOCIAL_LOGIN_PER_IP.attempts(); i++) {
            signIn(ip, "not-a-jwt").then().statusCode(401);
        }

        signIn(ip, "not-a-jwt").then().statusCode(429).header("Retry-After", notNullValue());
        signIn(uniqueIp(), "not-a-jwt").then().statusCode(401);
    }

    @Test
    void unverifiedGoogleEmailCannotCreateOrLinkAnAccount() {
        var email = uniqueEmail();
        registerUser(email);

        assertUnverifiedProviderEmail(signIn(idToken().email(email).emailVerified(false).sign()));
        assertUnverifiedProviderEmail(signIn(idToken().emailVerified(false).sign()));
        assertUnverifiedProviderEmail(signIn(idToken().emailVerified(null).sign()));
        assertUnverifiedProviderEmail(signIn(idToken().email(null).sign()));
        userIdBehind(accessToken(email, PASSWORD));
    }

    private static void assertUnverifiedProviderEmail(Response response) {
        response.then().statusCode(403)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/unverified-provider-email"));
    }

    static void assertInvalidIdToken(Response response) {
        response.then().statusCode(401)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/invalid-id-token"));
    }

    static String accessTokenFor(String idToken) {
        return signIn(idToken).then().statusCode(200).extract().path("accessToken");
    }

    static Response signIn(String ip, String idToken) {
        return given()
                .header("X-Forwarded-For", ip)
                .contentType(ContentType.JSON)
                .body(Map.of("idToken", idToken))
                .when().post("/api/v1/auth/oauth/google");
    }

    static Response signIn(String idToken) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("idToken", idToken))
                .when().post("/api/v1/auth/oauth/google");
    }

    static String userIdBehind(String accessToken) {
        return given().auth().oauth2(accessToken)
                .when().get("/api/v1/test/me")
                .then().statusCode(200)
                .extract().asString();
    }
}
