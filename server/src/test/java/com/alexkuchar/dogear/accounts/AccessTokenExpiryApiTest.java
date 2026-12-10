package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.MutableClock;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;

class AccessTokenExpiryApiTest extends ApiTest {

    private static final String ADMIN_ROUTE = "/api/v1/admin/test/ping";

    @Autowired
    private MutableClock clock;

    @Test
    void accessTokenIsAcceptedUntilFifteenMinutesHavePassed() {
        var token = adminAccessToken();

        clock.advance(Duration.ofMinutes(14).plusSeconds(58));

        given().auth().oauth2(token)
                .when().get(ADMIN_ROUTE)
                .then().statusCode(200);
    }

    @Test
    void accessTokenIsRejectedAfterFifteenMinutes() {
        var token = adminAccessToken();

        clock.advance(Duration.ofMinutes(15).plusSeconds(1));

        given().auth().oauth2(token)
                .when().get(ADMIN_ROUTE)
                .then().statusCode(401)
                .contentType("application/problem+json")
                .header("WWW-Authenticate", containsString("invalid_token"));
    }
}
