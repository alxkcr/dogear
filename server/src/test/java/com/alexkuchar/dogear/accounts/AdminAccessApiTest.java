package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;

class AdminAccessApiTest extends ApiTest {

    private static final String ADMIN_ROUTE = "/api/v1/admin/test/ping";

    @Test
    void unauthenticatedRequestGetsUnauthorizedProblem() {
        given()
                .when().get(ADMIN_ROUTE)
                .then().statusCode(401)
                .contentType("application/problem+json")
                .header("WWW-Authenticate", startsWith("Bearer"))
                .body("status", equalTo(401))
                .body("title", equalTo("Unauthorized"))
                .body("instance", equalTo(ADMIN_ROUTE));
    }

    @Test
    void malformedTokenGetsUnauthorizedProblem() {
        given()
                .auth().oauth2("not-a-jwt")
                .when().get(ADMIN_ROUTE)
                .then().statusCode(401)
                .contentType("application/problem+json")
                .body("status", equalTo(401));
    }

    @Test
    void userGetsForbiddenProblem() {
        given()
                .auth().oauth2(userAccessToken())
                .when().get(ADMIN_ROUTE)
                .then().statusCode(403)
                .contentType("application/problem+json")
                .body("status", equalTo(403))
                .body("title", equalTo("Forbidden"))
                .body("instance", equalTo(ADMIN_ROUTE));
    }

    @Test
    void bootstrappedAdminIsAllowed() {
        given()
                .auth().oauth2(adminAccessToken())
                .when().get(ADMIN_ROUTE)
                .then().statusCode(200)
                .body(equalTo("pong"));
    }
}
