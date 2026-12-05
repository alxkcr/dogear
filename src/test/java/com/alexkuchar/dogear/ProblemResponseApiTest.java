package com.alexkuchar.dogear;

import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;

class ProblemResponseApiTest extends ApiTest {

    @Test
    void unknownPathReturnsNotFoundProblem() {
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/does-not-exist")
                .then().statusCode(404)
                .contentType("application/problem+json")
                .body("status", equalTo(404))
                .body("title", equalTo("Not Found"));
    }

    @Test
    void unknownPathWithoutTokenReturnsUnauthorizedProblem() {
        given()
                .when().get("/api/v1/does-not-exist")
                .then().statusCode(401)
                .contentType("application/problem+json")
                .body("status", equalTo(401));
    }

    @Test
    void unhandledErrorReturnsInternalServerErrorProblemWithoutDetails() {
        given()
                .when().get("/test/failing")
                .then().statusCode(500)
                .contentType("application/problem+json")
                .body("status", equalTo(500))
                .body("title", equalTo("Internal Server Error"))
                .body(not(containsString("secret internal detail")));
    }

    @Test
    void accessDeniedInsideControllerIsForbiddenNotInternalError() {
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/test/access-denied")
                .then().statusCode(403)
                .contentType("application/problem+json")
                .body("status", equalTo(403))
                .body(not(containsString("secret internal detail")));
    }

    @Test
    void authenticationFailureInsideControllerIsUnauthorizedNotInternalError() {
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/test/authentication-failure")
                .then().statusCode(401)
                .header("WWW-Authenticate", equalTo("Bearer"))
                .contentType("application/problem+json")
                .body("status", equalTo(401))
                .body(not(containsString("secret internal detail")));
    }
}
