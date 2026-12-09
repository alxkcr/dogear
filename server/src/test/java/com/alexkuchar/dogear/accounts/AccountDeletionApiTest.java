package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

class AccountDeletionApiTest extends ApiTest {

    @BeforeEach
    void resetApple() {
        AppleIdServer.reset();
    }

    @Test
    void deletedAccountCanNoLongerSignInOrUseItsTokens() {
        var email = uniqueEmail();
        registerUser(email);
        var tokens = login(email);
        var accessToken = tokens.getString("accessToken");
        var refreshToken = tokens.getString("refreshToken");

        delete(accessToken).then().statusCode(204);

        given().contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", PASSWORD))
                .when().post("/api/v1/auth/login")
                .then().statusCode(401);
        given().contentType(ContentType.JSON)
                .body(Map.of("refreshToken", refreshToken))
                .when().post("/api/v1/auth/refresh")
                .then().statusCode(401);
        given().auth().oauth2(accessToken).when().get("/api/v1/me").then().statusCode(401);
    }

    @Test
    void emailOfADeletedAccountCanRegisterAgain() {
        var email = uniqueEmail();
        registerUser(email);

        delete(accessToken(email, PASSWORD)).then().statusCode(204);
        registerUser(email);

        given().auth().oauth2(accessToken(email, PASSWORD)).when().get("/api/v1/me").then().statusCode(200);
    }

    @Test
    void deletingAnAppleAccountRevokesItsAppleRefreshToken() {
        var apple = AppleIdServer.idToken();
        var grant = AppleIdServer.grantFor(apple);
        String accessToken = AppleSignInApiTest.signIn(apple.sign(), grant.code())
                .then().statusCode(200).extract().path("accessToken");

        delete(accessToken).then().statusCode(204);

        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> assertThat(AppleIdServer.revocationRequests())
                        .anySatisfy(revocation -> assertThat(revocation)
                                .containsEntry("token", grant.refreshToken())
                                .containsEntry("token_type_hint", "refresh_token")
                                .containsEntry("client_id", AppleIdServer.CLIENT_ID)));
    }

    @Test
    void deletingNeedsAnAccessToken() {
        given().when().delete("/api/v1/me").then().statusCode(401);
    }

    private static JsonPath login(String email) {
        return given().contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", PASSWORD))
                .when().post("/api/v1/auth/login")
                .then().statusCode(200)
                .extract().jsonPath();
    }

    static Response delete(String accessToken) {
        return given().auth().oauth2(accessToken).when().delete("/api/v1/me");
    }
}
