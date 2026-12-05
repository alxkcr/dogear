package com.alexkuchar.dogear.catalog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;

class EditionsAndAuthorsApiTest extends CatalogApiTest {

    private static final String DUNE = "/works/OL893414W";
    private static final String THE_SHINING = "/works/OL81633W";

    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void importCatalogOnce() {
        if (!catalogImported()) {
            importCatalog(adminAccessToken());
        }
    }

    private boolean catalogImported() {
        return jdbc.sql("""
                SELECT count(*) FROM batch_job_execution e
                JOIN batch_job_instance i ON i.job_instance_id = e.job_instance_id
                WHERE i.job_name = 'catalogImport' AND e.status = 'COMPLETED'
                """).query(Long.class).single() > 0;
    }

    @Test
    void readersCanListTheEditionsOfABook() {
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/{id}/editions", bookId(DUNE))
                .then().statusCode(200)
                .body("page.totalElements", equalTo(3))
                .body("content.isbn13", containsInAnyOrder("9780575122796", "9786064312617", null))
                .body("content.find { it.isbn13 == '9786064312617' }.publisher", equalTo("Nemira Publishing House"))
                .body("content.find { it.isbn13 == '9786064312617' }.language", equalTo("rum"))
                .body("content.find { it.isbn13 == '9786064312617' }.publishDate", equalTo("2021"))
                .body("content.find { it.isbn13 == '9786064312617' }.pageCount", equalTo(734));
    }

    @Test
    void editionsOfAnUnknownBookAreNotFound() {
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/{id}/editions", UUID.randomUUID())
                .then().statusCode(404)
                .contentType("application/problem+json");
    }

    @Test
    void readersCanViewAnAuthor() {
        var reader = userAccessToken();

        given()
                .auth().oauth2(reader)
                .when().get("/api/v1/authors/{id}", authorOf(reader, DUNE))
                .then().statusCode(200)
                .body("name", equalTo("Frank Herbert"))
                .body("openLibraryKey", equalTo("/authors/OL79034A"))
                .body("birthDate", equalTo("8 October 1920"))
                .body("bio", startsWith("Franklin Patrick Herbert Jr."));
    }

    @Test
    void unknownAuthorIsNotFound() {
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/authors/{id}", UUID.randomUUID())
                .then().statusCode(404)
                .contentType("application/problem+json");
    }

    @Test
    void readersCanBrowseAnAuthorsBooksPageByPage() {
        var reader = userAccessToken();
        var stephenKing = authorOf(reader, THE_SHINING);

        var first = given()
                .auth().oauth2(reader)
                .queryParam("size", 5)
                .when().get("/api/v1/authors/{id}/books", stephenKing)
                .then().statusCode(200)
                .body("content.size()", equalTo(5))
                .body("page.number", equalTo(0))
                .body("page.size", equalTo(5))
                .extract().jsonPath();
        var total = first.getInt("page.totalElements");
        var pages = first.getInt("page.totalPages");
        assertThat(total).isGreaterThan(5);

        var books = new ArrayList<Map<String, Object>>();
        for (var page = 0; page < pages; page++) {
            books.addAll(given()
                    .auth().oauth2(reader)
                    .queryParam("page", page)
                    .queryParam("size", 5)
                    .when().get("/api/v1/authors/{id}/books", stephenKing)
                    .then().statusCode(200)
                    .extract().jsonPath().<Map<String, Object>>getList("content"));
        }

        var titles = books.stream().map(book -> (String) book.get("title")).toList();
        assertThat(titles).hasSize(total).contains("The Shining", "Carrie").doesNotContain("Dune");
        assertThat(titles).isSortedAccordingTo(Comparator.naturalOrder());
        assertThat(books).allSatisfy(book -> assertThat(book.get("authors").toString()).contains("Stephen King"));
    }

    @Test
    void booksOfAnUnknownAuthorAreNotFound() {
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/authors/{id}/books", UUID.randomUUID())
                .then().statusCode(404)
                .contentType("application/problem+json");
    }

    @Test
    void oversizedAuthorPagesAreRejected() {
        var reader = userAccessToken();

        given()
                .auth().oauth2(reader)
                .queryParam("size", 101)
                .when().get("/api/v1/authors/{id}/books", authorOf(reader, THE_SHINING))
                .then().statusCode(400)
                .contentType("application/problem+json");
    }

    private String authorOf(String reader, String workKey) {
        return given()
                .auth().oauth2(reader)
                .when().get("/api/v1/books/{id}", bookId(workKey))
                .then().statusCode(200)
                .extract().path("authors[0].id");
    }
}
