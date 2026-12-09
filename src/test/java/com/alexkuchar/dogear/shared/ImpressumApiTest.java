package com.alexkuchar.dogear.shared;

import com.alexkuchar.dogear.ApiTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;

class ImpressumApiTest extends ApiTest {

    @Test
    void servesImpressumPageWithoutLogin() {
        given()
                .accept("text/html")
                .when().get("/impressum")
                .then().statusCode(200)
                .contentType(containsString("text/html"))
                .body(allOf(
                        containsString("Impressum"),
                        containsString("Erika Mustermann"),
                        containsString("Musterstraße 1"),
                        containsString("12345 Musterstadt"),
                        containsString("Deutschland"),
                        containsString("impressum@dogear.test"),
                        containsString("+49 30 1234567")));
    }

    @Test
    void creditsOpenLibraryForBookDataAndCovers() {
        given()
                .accept("text/html")
                .when().get("/impressum")
                .then().statusCode(200)
                .body(allOf(
                        containsString("<a href=\"https://openlibrary.org\">Open Library</a>"),
                        containsString("Covers are removed on request")));
    }

    @Test
    void servesImpressumAsJsonForApiClients() {
        given()
                .accept(ContentType.JSON)
                .when().get("/impressum")
                .then().statusCode(200)
                .contentType(ContentType.JSON)
                .body("operator.name", equalTo("Erika Mustermann"))
                .body("operator.street", equalTo("Musterstraße 1"))
                .body("operator.postalCode", equalTo("12345"))
                .body("operator.city", equalTo("Musterstadt"))
                .body("operator.country", equalTo("Deutschland"))
                .body("operator.email", equalTo("impressum@dogear.test"))
                .body("operator.phone", equalTo("+49 30 1234567"))
                .body("attribution.name", equalTo("Open Library"))
                .body("attribution.url", equalTo("https://openlibrary.org"));
    }
}
