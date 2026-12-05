package com.alexkuchar.dogear;

import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

class VirtualThreadsApiTest extends ApiTest {

    @Test
    void handlesRequestsOnVirtualThreads() {
        given()
                .when().get("/test/thread")
                .then().statusCode(200)
                .body(equalTo("true"));
    }
}
