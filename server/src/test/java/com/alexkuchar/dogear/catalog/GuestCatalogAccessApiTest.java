package com.alexkuchar.dogear.catalog;

import com.alexkuchar.dogear.ApiTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;

class GuestCatalogAccessApiTest extends ApiTest {

    @Test
    void guestCanSearchBooks() {
        given()
                .queryParam("genre", "FANTASY")
                .when().get("/api/v1/books/search")
                .then().statusCode(200);
    }

    @Test
    void guestCanSearchOpenLibrary() {
        given().when().get("/api/v1/books/search/open-library").then().statusCode(400);
    }

    @Test
    void guestCanBrowseGenres() {
        given().when().get("/api/v1/genres").then().statusCode(200);
        given().when().get("/api/v1/genres/{genre}/books", "FANTASY").then().statusCode(200);
    }

    @Test
    void guestReachesBooksEditionsAndAuthors() {
        var unknown = UUID.randomUUID();
        given().when().get("/api/v1/books/{id}", unknown).then().statusCode(404);
        given().when().get("/api/v1/books/{id}/editions", unknown).then().statusCode(404);
        given().when().get("/api/v1/authors/{id}", unknown).then().statusCode(404);
        given().when().get("/api/v1/authors/{id}/books", unknown).then().statusCode(404);
    }

    @Test
    void guestReachesIsbnAndOpenLibraryLookups() {
        given().when().get("/api/v1/books/isbn/{isbn}", "not-an-isbn").then().statusCode(400);
        given().when().get("/api/v1/books/open-library/works/{workId}", "not-a-work").then().statusCode(400);
    }

    @Test
    void guestStillNeedsAnAccountForPersonalAndAdminRoutes() {
        given().when().get("/api/v1/me/reading").then().statusCode(401);
        given().when().get("/api/v1/me/shelf").then().statusCode(401);
        given().when().get("/api/v1/admin/reviews/reported").then().statusCode(401);
    }
}
