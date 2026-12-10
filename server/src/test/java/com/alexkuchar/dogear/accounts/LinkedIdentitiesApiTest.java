package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import static com.alexkuchar.dogear.accounts.GoogleSignInApiTest.userIdBehind;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;

class LinkedIdentitiesApiTest extends ApiTest {

    private static final String IDENTITIES = "/api/v1/me/identities";

    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void resetProviders() {
        GoogleJwksServer.serveKeys();
        AppleIdServer.reset();
    }

    @Test
    void passwordAccountHasNoLinkedIdentities() {
        identities(userAccessToken()).then().statusCode(200).body("$", empty());
    }

    @Test
    void googleSignInShowsUpAsLinkedIdentity() {
        var accessToken = GoogleSignInApiTest.accessTokenFor(GoogleJwksServer.idToken().sign());

        identities(accessToken).then().statusCode(200)
                .body("$", hasSize(1))
                .body("[0].id", notNullValue())
                .body("[0].provider", equalTo("GOOGLE"))
                .body("[0].linkedAt", notNullValue());
    }

    @Test
    void loggedInUserLinksGoogleAndThenSignsInWithIt() {
        var accessToken = userAccessToken();
        var google = GoogleJwksServer.idToken();

        linkGoogle(accessToken, google.sign()).then().statusCode(201)
                .body("provider", equalTo("GOOGLE"))
                .body("id", notNullValue());

        identities(accessToken).then().body("provider", contains("GOOGLE"));
        assertThat(userIdBehind(GoogleSignInApiTest.accessTokenFor(google.sign())))
                .isEqualTo(userIdBehind(accessToken));
    }

    @Test
    void loggedInUserLinksAppleAndItsRefreshTokenIsStored() {
        var accessToken = userAccessToken();
        var apple = AppleIdServer.idToken();
        var grant = AppleIdServer.grantFor(apple);

        linkApple(accessToken, apple.sign(), grant.code()).then().statusCode(201)
                .body("provider", equalTo("APPLE"));

        assertThat(jdbc.sql("SELECT provider_refresh_token FROM linked_identities WHERE subject = ?")
                .param(apple.subject()).query(String.class).single()).isEqualTo(grant.refreshToken());
        assertThat(userIdBehind(AppleSignInApiTest.accessTokenFor(apple))).isEqualTo(userIdBehind(accessToken));
    }

    @Test
    void appleRelayEmailCanBeLinkedToAnAccountWithAnotherEmail() {
        var accessToken = GoogleSignInApiTest.accessTokenFor(GoogleJwksServer.idToken().sign());
        var apple = AppleIdServer.idToken();

        linkApple(accessToken, apple.sign(), AppleIdServer.grantFor(apple).code()).then().statusCode(201);

        identities(accessToken).then().body("provider", containsInAnyOrder("GOOGLE", "APPLE"));
    }

    @Test
    void linkingAnIdentityTwiceIsHarmless() {
        var accessToken = userAccessToken();
        var google = GoogleJwksServer.idToken();
        var linkedId = linkGoogle(accessToken, google.sign()).then().statusCode(201).extract().path("id");

        linkGoogle(accessToken, google.sign()).then().statusCode(200).body("id", equalTo(linkedId));
        identities(accessToken).then().body("$", hasSize(1));
    }

    @Test
    void identityLinkedToAnotherAccountCannotBeLinked() {
        var google = GoogleJwksServer.idToken();
        GoogleSignInApiTest.accessTokenFor(google.sign());

        linkGoogle(userAccessToken(), google.sign()).then().statusCode(409)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/identity-already-linked"));
    }

    @Test
    void linkingNeedsAValidProviderToken() {
        var accessToken = userAccessToken();

        GoogleSignInApiTest.assertInvalidIdToken(linkGoogle(accessToken, "not-a-jwt"));
        var apple = AppleIdServer.idToken();
        linkApple(accessToken, apple.sign(), "unknown-code").then().statusCode(401);
        identities(accessToken).then().body("$", empty());
    }

    @Test
    void unlinkingRemovesTheIdentity() {
        var accessToken = userAccessToken();
        var google = GoogleJwksServer.idToken();
        String id = linkGoogle(accessToken, google.sign()).then().statusCode(201).extract().path("id");

        unlink(accessToken, id).then().statusCode(204);

        identities(accessToken).then().body("$", empty());
        assertThat(userIdBehind(GoogleSignInApiTest.accessTokenFor(google.sign())))
                .isNotEqualTo(userIdBehind(accessToken));
    }

    @Test
    void unlinkingAppleRevokesTheAppleRefreshToken() {
        var accessToken = userAccessToken();
        var apple = AppleIdServer.idToken();
        var grant = AppleIdServer.grantFor(apple);
        String id = linkApple(accessToken, apple.sign(), grant.code()).then().statusCode(201).extract().path("id");

        unlink(accessToken, id).then().statusCode(204);

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> assertThat(AppleIdServer.revocationRequests())
                .singleElement().satisfies(revocation -> assertThat(revocation)
                        .containsEntry("token", grant.refreshToken())
                        .containsEntry("token_type_hint", "refresh_token")
                        .containsEntry("client_id", AppleIdServer.CLIENT_ID)
                        .containsKey("client_secret")));
    }

    @Test
    void appleIdentityOfAnotherAccountIsRejectedWithoutRedeemingTheCode() {
        var apple = AppleIdServer.idToken();
        AppleSignInApiTest.accessTokenFor(apple);
        AppleIdServer.reset();

        linkApple(userAccessToken(), apple.sign(), AppleIdServer.grantFor(apple).code()).then().statusCode(409);

        assertThat(AppleIdServer.tokenRequestCount()).isZero();
    }

    @Test
    void lastWayToSignInCannotBeUnlinked() {
        var accessToken = GoogleSignInApiTest.accessTokenFor(GoogleJwksServer.idToken().sign());
        String googleId = identities(accessToken).then().extract().path("[0].id");
        var apple = AppleIdServer.idToken();
        String appleId = linkApple(accessToken, apple.sign(), AppleIdServer.grantFor(apple).code())
                .then().statusCode(201).extract().path("id");

        unlink(accessToken, googleId).then().statusCode(204);
        unlink(accessToken, appleId).then().statusCode(409)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/last-login-method"));

        identities(accessToken).then().body("provider", contains("APPLE"));
    }

    @Test
    void identitiesOfOtherAccountsCannotBeUnlinked() {
        var owner = GoogleSignInApiTest.accessTokenFor(GoogleJwksServer.idToken().sign());
        String id = identities(owner).then().extract().path("[0].id");

        unlink(userAccessToken(), id).then().statusCode(404);
        unlink(userAccessToken(), UUID.randomUUID().toString()).then().statusCode(404);
        identities(owner).then().body("$", hasSize(1));
    }

    @Test
    void identitiesNeedAnAccessToken() {
        given().when().get(IDENTITIES).then().statusCode(401);
        given().contentType(ContentType.JSON).body(Map.of("idToken", GoogleJwksServer.idToken().sign()))
                .when().post(IDENTITIES + "/google").then().statusCode(401);
        given().when().delete(IDENTITIES + "/" + UUID.randomUUID()).then().statusCode(401);
    }

    private static Response identities(String accessToken) {
        return given().auth().oauth2(accessToken).when().get(IDENTITIES);
    }

    private static Response linkGoogle(String accessToken, String idToken) {
        return given().auth().oauth2(accessToken)
                .contentType(ContentType.JSON)
                .body(Map.of("idToken", idToken))
                .when().post(IDENTITIES + "/google");
    }

    private static Response linkApple(String accessToken, String idToken, String authorizationCode) {
        return given().auth().oauth2(accessToken)
                .contentType(ContentType.JSON)
                .body(Map.of("idToken", idToken, "authorizationCode", authorizationCode))
                .when().post(IDENTITIES + "/apple");
    }

    private static Response unlink(String accessToken, String id) {
        return given().auth().oauth2(accessToken).when().delete(IDENTITIES + "/" + id);
    }
}
