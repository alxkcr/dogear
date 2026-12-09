package com.alexkuchar.dogear.catalog;

import java.util.UUID;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

class BookApiTest extends CatalogApiTest {

    @Test
    void unknownBookIsNotFound() {
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/{id}", UUID.randomUUID())
                .then().statusCode(404)
                .contentType("application/problem+json")
                .body("status", equalTo(404));
    }

    @Test
    void malformedBookIdIsABadRequest() {
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/{id}", "not-a-uuid")
                .then().statusCode(400)
                .contentType("application/problem+json");
    }
}
