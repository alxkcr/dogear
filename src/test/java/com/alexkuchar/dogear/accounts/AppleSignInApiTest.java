package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import com.nimbusds.jose.crypto.ECDSAVerifier;
import com.nimbusds.jwt.SignedJWT;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import static com.alexkuchar.dogear.accounts.AppleIdServer.grantFor;
import static com.alexkuchar.dogear.accounts.AppleIdServer.idToken;
import static com.alexkuchar.dogear.accounts.GoogleSignInApiTest.userIdBehind;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

class AppleSignInApiTest extends ApiTest {

    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void resetApple() {
        AppleIdServer.reset();
    }

    @Test
    void newAppleUserWithRelayEmailGetsNewAccountAndAppleRefreshTokenIsStored() throws Exception {
        var token = idToken();
        var grant = grantFor(token);

        var accessToken = signIn(token.sign(), grant.code()).then().statusCode(200)
                .body("tokenType", equalTo("Bearer"))
                .body("refreshToken", notNullValue())
                .extract().path("accessToken").toString();

        var userId = userIdBehind(accessToken);
        given().auth().oauth2(accessToken).when().get("/api/v1/me").then().statusCode(200)
                .body("email", equalTo(token.email()))
                .body("emailVerified", equalTo(true));
        assertThat(storedAppleRefreshToken(token.subject())).isEqualTo(grant.refreshToken());
        assertThat(jdbc.sql("SELECT user_id::text FROM linked_identities WHERE subject = ?")
                .param(token.subject()).query(String.class).single()).isEqualTo(userId);

        var tokenRequest = AppleIdServer.lastTokenRequest();
        assertThat(tokenRequest).containsEntry("grant_type", "authorization_code")
                .containsEntry("code", grant.code())
                .containsEntry("client_id", AppleIdServer.CLIENT_ID);
        var clientSecret = SignedJWT.parse(tokenRequest.get("client_secret"));
        assertThat(clientSecret.verify(new ECDSAVerifier(AppleIdServer.clientPublicKey()))).isTrue();
        assertThat(clientSecret.getHeader().getKeyID()).isEqualTo(AppleIdServer.KEY_ID);
        assertThat(clientSecret.getJWTClaimsSet().getIssuer()).isEqualTo(AppleIdServer.TEAM_ID);
        assertThat(clientSecret.getJWTClaimsSet().getSubject()).isEqualTo(AppleIdServer.CLIENT_ID);
        assertThat(clientSecret.getJWTClaimsSet().getAudience()).isEqualTo(List.of(AppleIdServer.ISSUER));
    }

    @Test
    void returningAppleUserSignsIntoSameAccountAndLatestAppleRefreshTokenIsKept() {
        var first = idToken();
        var firstUserId = userIdBehind(accessTokenFor(first));

        var later = idToken().subject(first.subject()).email("changed-" + first.email()).emailVerified(true);
        var laterGrant = grantFor(later);
        var laterUserId = userIdBehind(signIn(later.sign(), laterGrant.code()).then().statusCode(200)
                .extract().path("accessToken"));

        assertThat(laterUserId).isEqualTo(firstUserId);
        assertThat(storedAppleRefreshToken(first.subject())).isEqualTo(laterGrant.refreshToken());
    }

    @Test
    void verifiedRealAppleEmailLinksToVerifiedAccountWithThatEmail() {
        var email = uniqueEmail();
        registerUser(email);
        jdbc.sql("UPDATE users SET email_verified = true WHERE email = ?").param(email).update();
        var passwordUserId = userIdBehind(accessToken(email, PASSWORD));

        assertThat(userIdBehind(accessTokenFor(idToken().email(email)))).isEqualTo(passwordUserId);
    }

    @Test
    void differentRelayEmailsAreDifferentAccounts() {
        assertThat(userIdBehind(accessTokenFor(idToken())))
                .isNotEqualTo(userIdBehind(accessTokenFor(idToken())));
    }

    @Test
    void appleEmailWithoutVerificationCannotCreateAnAccount() {
        var unverified = idToken().emailVerified("false");
        signIn(unverified.sign(), grantFor(unverified).code()).then().statusCode(403)
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/unverified-provider-email"));
        var withoutEmail = idToken().email(null);
        signIn(withoutEmail.sign(), grantFor(withoutEmail).code()).then().statusCode(403);
    }

    @Test
    void rejectsIdTokensAppleDidNotIssueForDogear() {
        assertInvalidIdToken(idToken().audience("com.example.other"));
        assertInvalidIdToken(idToken().issuer("https://accounts.google.com"));
        assertInvalidIdToken(idToken().signedBy(GoogleJwksServer.generateKey()));
        var now = Instant.now();
        assertInvalidIdToken(idToken().validBetween(now.minusSeconds(3600), now.minusSeconds(600)));
        GoogleSignInApiTest.assertInvalidIdToken(signIn("not-a-jwt", "code"));
    }

    @Test
    void rejectsAuthorizationCodeAppleDoesNotAccept() {
        signIn(idToken().sign(), "unknown-code").then().statusCode(401)
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/invalid-authorization-code"));
    }

    @Test
    void rejectsAuthorizationCodeIssuedToAnotherAppleUser() {
        var someoneElse = grantFor(idToken());

        signIn(idToken().sign(), someoneElse.code()).then().statusCode(401)
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/invalid-authorization-code"));
    }

    @Test
    void answersServiceUnavailableWhileAppleCannotExchangeTheCode() {
        AppleIdServer.failTokenRequests(500);
        var token = idToken();

        signIn(token.sign(), grantFor(token).code()).then().statusCode(503)
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/provider-unavailable"));
    }

    @Test
    void requiresAnAuthorizationCode() {
        signIn(Map.of("idToken", idToken().sign())).then().statusCode(400);
    }

    @Test
    void newAccountTakesTheNameTheAppPassesOnFirstSignInOrTheEmailsLocalPart() {
        var named = idToken();
        var withName = new HashMap<String, Object>(Map.of("idToken", named.sign(),
                "authorizationCode", grantFor(named).code(), "name", "  Ada Lovelace "));
        var namedAccessToken = signIn(withName).then().statusCode(200).extract().path("accessToken").toString();
        displayNameOf(namedAccessToken, "Ada Lovelace");

        var unnamed = idToken();
        displayNameOf(accessTokenFor(unnamed), unnamed.email().substring(0, unnamed.email().indexOf('@')));
    }

    @Test
    void tokenWithNonceNeedsTheRawNonceWhoseSha256ItCarries() {
        var rawNonce = "nonce-" + UUID.randomUUID();
        var token = idToken().nonce(sha256Hex(rawNonce));

        signIn(withNonce(token, rawNonce)).then().statusCode(200);
        GoogleSignInApiTest.assertInvalidIdToken(signIn(withNonce(token, "another-nonce")));
        GoogleSignInApiTest.assertInvalidIdToken(signIn(token.sign(), grantFor(token).code()));
        GoogleSignInApiTest.assertInvalidIdToken(signIn(withNonce(idToken(), rawNonce)));
    }

    private static Map<String, Object> withNonce(AppleIdServer.IdToken token, String nonce) {
        return Map.of("idToken", token.sign(), "authorizationCode", grantFor(token).code(), "nonce", nonce);
    }

    private static String sha256Hex(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void displayNameOf(String accessToken, String displayName) {
        given().auth().oauth2(accessToken).when().get("/api/v1/me").then().statusCode(200)
                .body("displayName", equalTo(displayName));
    }

    private static void assertInvalidIdToken(AppleIdServer.IdToken token) {
        GoogleSignInApiTest.assertInvalidIdToken(signIn(token.sign(), grantFor(token).code()));
    }

    static String accessTokenFor(AppleIdServer.IdToken token) {
        return signIn(token.sign(), grantFor(token).code()).then().statusCode(200).extract().path("accessToken");
    }

    private String storedAppleRefreshToken(String subject) {
        return jdbc.sql("SELECT provider_refresh_token FROM linked_identities WHERE provider = 'APPLE' AND subject = ?")
                .param(subject).query(String.class).single();
    }

    static Response signIn(String idToken, String authorizationCode) {
        var body = new HashMap<String, Object>();
        body.put("idToken", idToken);
        body.put("authorizationCode", authorizationCode);
        return signIn(body);
    }

    static Response signIn(Map<String, Object> body) {
        return given()
                .contentType(ContentType.JSON)
                .body(body)
                .when().post("/api/v1/auth/oauth/apple");
    }
}
