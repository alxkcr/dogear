package com.alexkuchar.dogear;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;

@Import(ProblemResponseApiTest.FailingEndpoint.class)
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

    @TestConfiguration
    @RestController
    static class FailingEndpoint {

        @GetMapping("/test/failing")
        String fail() {
            throw new IllegalStateException("secret internal detail");
        }
    }
}
