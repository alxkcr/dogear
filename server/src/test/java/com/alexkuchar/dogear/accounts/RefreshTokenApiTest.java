package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.MutableClock;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.notNullValue;

class RefreshTokenApiTest extends ApiTest {

    @Autowired
    private MutableClock clock;

    @Test
    void loginReturnsRefreshTokenValidForThirtyDays() {
        var email = uniqueEmail();
        registerUser(email);

        login(email).then().statusCode(200)
                .body("refreshToken", notNullValue())
                .body("refreshExpiresIn", equalTo(30 * 24 * 60 * 60));
    }

    @Test
    void refreshReturnsNewWorkingPair() {
        var refreshToken = loggedInRefreshToken();

        var pair = refresh(refreshToken).then().statusCode(200)
                .body("tokenType", equalTo("Bearer"))
                .body("expiresIn", equalTo(900))
                .extract().jsonPath();

        assertThat(pair.getString("refreshToken")).isNotBlank().isNotEqualTo(refreshToken);
        given().auth().oauth2(pair.getString("accessToken"))
                .when().get("/api/v1/test/me")
                .then().statusCode(200);
        refresh(pair.getString("refreshToken")).then().statusCode(200);
    }

    @Test
    void usedRefreshTokenIsRejected() {
        var refreshToken = loggedInRefreshToken();
        refresh(refreshToken).then().statusCode(200);

        refresh(refreshToken).then().statusCode(401)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/invalid-refresh-token"));
    }

    @Test
    void reusingRotatedTokenRevokesItsSuccessors() {
        var stolen = loggedInRefreshToken();
        var successor = refresh(stolen).then().statusCode(200).extract().path("refreshToken").toString();

        refresh(stolen).then().statusCode(401);

        refresh(successor).then().statusCode(401);
    }

    @Test
    void reuseDoesNotAffectOtherSessionsOfTheSameUser() {
        var email = uniqueEmail();
        registerUser(email);
        var phone = login(email).then().extract().path("refreshToken").toString();
        var laptop = login(email).then().extract().path("refreshToken").toString();
        refresh(phone).then().statusCode(200);

        refresh(phone).then().statusCode(401);

        refresh(laptop).then().statusCode(200);
    }

    @Test
    void unknownAndMalformedTokensGetTheSameProblem() {
        var unknown = refresh("A".repeat(43)).then().statusCode(401).extract().jsonPath();
        var malformed = refresh("not a token").then().statusCode(401).extract().jsonPath();

        assertThat(malformed.getString("type")).isEqualTo(unknown.getString("type"));
        assertThat(malformed.getString("detail")).isEqualTo(unknown.getString("detail"));
    }

    @Test
    void refreshTokenWorksUntilThirtyDaysAfterLogin() {
        var refreshToken = loggedInRefreshToken();

        clock.advance(Duration.ofDays(30).minusMinutes(1));

        refresh(refreshToken).then().statusCode(200)
                .body("refreshExpiresIn", allOf(greaterThan(50), lessThanOrEqualTo(60)));
    }

    @Test
    void refreshTokenExpiresThirtyDaysAfterLogin() {
        var refreshToken = loggedInRefreshToken();

        clock.advance(Duration.ofDays(30));

        refresh(refreshToken).then().statusCode(401)
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/invalid-refresh-token"));
    }

    @Test
    void rotationDoesNotExtendTheSessionBeyondThirtyDays() {
        var first = loggedInRefreshToken();
        clock.advance(Duration.ofDays(20));
        var second = refresh(first).then().statusCode(200).extract().path("refreshToken").toString();

        clock.advance(Duration.ofDays(10));

        refresh(second).then().statusCode(401);
    }

    @Test
    void logoutRevokesTheRefreshToken() {
        var refreshToken = loggedInRefreshToken();

        logout(refreshToken).then().statusCode(204);

        refresh(refreshToken).then().statusCode(401);
    }

    @Test
    void logoutAfterRotationEndsTheSession() {
        var first = loggedInRefreshToken();
        var second = refresh(first).then().statusCode(200).extract().path("refreshToken").toString();

        logout(second).then().statusCode(204);

        refresh(second).then().statusCode(401);
    }

    @Test
    void logoutWithUnknownTokenLooksTheSame() {
        logout("A".repeat(43)).then().statusCode(204);
    }

    @Test
    void rejectsRefreshWithoutToken() {
        given().contentType(ContentType.JSON).body(Map.of())
                .when().post("/api/v1/auth/refresh")
                .then().statusCode(400)
                .contentType("application/problem+json");
    }

    static Response login(String email) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", PASSWORD))
                .when().post("/api/v1/auth/login");
    }

    static Response logout(String refreshToken) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("refreshToken", refreshToken))
                .when().post("/api/v1/auth/logout");
    }

    static Response refresh(String refreshToken) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("refreshToken", refreshToken))
                .when().post("/api/v1/auth/refresh");
    }

    static String loggedInRefreshToken() {
        var email = uniqueEmail();
        registerUser(email);
        return login(email).then().statusCode(200).extract().path("refreshToken");
    }
}
