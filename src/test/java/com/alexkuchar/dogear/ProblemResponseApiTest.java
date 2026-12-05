package com.alexkuchar.dogear;

import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;

class ProblemResponseApiTest extends ApiTest {

    @Test
    void unknownPathReturnsNotFoundProblem() {
        given()
                .when().get("/api/v1/does-not-exist")
                .then().statusCode(404)
                .contentType("application/problem+json")
                .body("status", equalTo(404))
                .body("title", equalTo("Not Found"));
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
}
