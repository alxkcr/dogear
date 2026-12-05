package com.alexkuchar.dogear.catalog;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

class IsbnLookupApiTest extends CatalogApiTest {

    private static String admin;

    @BeforeEach
    void importCatalogOnce() {
        if (admin == null) {
            admin = adminAccessToken();
            importCatalog(admin);
        }
    }

    @Test
    void anIsbn13WithHyphensFindsTheEditionAndItsBook() {
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/isbn/{isbn}", "978-606-431-261-7")
                .then().statusCode(200)
                .body("isbn", equalTo("9786064312617"))
                .body("edition.openLibraryKey", equalTo("/books/OL62445412M"))
                .body("edition.isbn13", equalTo("9786064312617"))
                .body("edition.publisher", equalTo("Nemira Publishing House"))
                .body("edition.language", equalTo("rum"))
                .body("edition.publishDate", equalTo("2021"))
                .body("edition.pageCount", equalTo(734))
                .body("book.id", equalTo(bookId("/works/OL893414W").toString()))
                .body("book.title", equalTo("Dune"))
                .body("book.authors[0].name", equalTo("Frank Herbert"));
    }

    @Test
    void everyIsbnOfAnEditionFindsIt() {
        var lookups = Map.of("9780670032624", "9780670032624", "0-670-87527-9", "9780670875276");
        lookups.forEach((isbn, normalized) -> given()
                    .auth().oauth2(userAccessToken())
                    .when().get("/api/v1/books/isbn/{isbn}", isbn)
                    .then().statusCode(200)
                    .body("isbn", equalTo(normalized))
                    .body("edition.openLibraryKey", equalTo("/books/OL24874305M"))
                    .body("edition.isbn13", equalTo("9780670032624"))
                    .body("book.openLibraryKey", equalTo("/works/OL14985961W")));
    }

    @Test
    void anIsbnSharedByEditionsFindsTheOneWithTheLowerOpenLibraryNumber() {
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/isbn/{isbn}", "9780735201446")
                .then().statusCode(200)
                .body("edition.openLibraryKey", equalTo("/books/OL7889437M"));
    }

    @Test
    void anInvalidIsbnIsABadRequest() {
        for (var isbn : new String[] {"9780441172710", "044117271", "not-an-isbn"}) {
            given()
                    .auth().oauth2(userAccessToken())
                    .when().get("/api/v1/books/isbn/{isbn}", isbn)
                    .then().statusCode(400)
                    .contentType("application/problem+json")
                    .body("type", equalTo("https://dogear.alexkuchar.com/problems/invalid-isbn"))
                    .body("title", equalTo("Invalid ISBN"))
                    .body("status", equalTo(400));
        }
    }

    @Test
    void aValidIsbnThatIsNotInTheCatalogIsNotFound() {
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/isbn/{isbn}", "9791090636071")
                .then().statusCode(404)
                .contentType("application/problem+json")
                .body("status", equalTo(404));
    }
}
