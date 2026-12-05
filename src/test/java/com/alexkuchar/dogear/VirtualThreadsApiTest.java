package com.alexkuchar.dogear;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

@Import(VirtualThreadsApiTest.ThreadEndpoint.class)
class VirtualThreadsApiTest extends ApiTest {

    @Test
    void handlesRequestsOnVirtualThreads() {
        given()
                .when().get("/test/thread")
                .then().statusCode(200)
                .body(equalTo("true"));
    }

    @TestConfiguration
    @RestController
    static class ThreadEndpoint {

        @GetMapping("/test/thread")
        String isVirtual() {
            return String.valueOf(Thread.currentThread().isVirtual());
        }
    }
}
