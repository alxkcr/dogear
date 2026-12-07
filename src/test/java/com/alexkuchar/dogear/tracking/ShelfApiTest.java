package com.alexkuchar.dogear.tracking;

import com.alexkuchar.dogear.MutableClock;
import com.alexkuchar.dogear.catalog.CatalogApiTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;

class ShelfApiTest extends CatalogApiTest {

    private static final String DUNE = "/works/OL893414W";
    private static final String THE_SHINING = "/works/OL81633W";
    private static final String ATOMIC_HABITS = "/works/OL17930368W";
    private static final int TOTAL_PAGES = 600;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private MutableClock clock;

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
    void readersCanPutABookOnTheirShelf() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);

        add(reader, dune, "WANT_TO_READ")
                .then().statusCode(201)
                .body("book.id", equalTo(dune.toString()))
                .body("book.title", equalTo("Dune"))
                .body("status", equalTo("WANT_TO_READ"));

        shelf(reader, Map.of())
                .then().statusCode(200)
                .body("content.book.title", contains("Dune"))
                .body("content.status", contains("WANT_TO_READ"))
                .body("page.totalElements", equalTo(1));
    }

    @Test
    void aBookCanBeOnTheShelfOnlyOnce() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, "WANT_TO_READ").then().statusCode(201);

        add(reader, dune, "READING")
                .then().statusCode(409)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/book-already-shelved"));

        shelf(reader, Map.of())
                .then().statusCode(200)
                .body("content.status", contains("WANT_TO_READ"));
    }

    @Test
    void unknownBooksCannotBeShelved() {
        add(userAccessToken(), UUID.randomUUID(), "READ")
                .then().statusCode(404)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/book-not-found"));
    }

    @Test
    void unknownStatusesAreRejected() {
        add(userAccessToken(), bookId(DUNE), "SKIMMED")
                .then().statusCode(400)
                .contentType("application/problem+json");
    }

    @Test
    void readersCanChangeTheStatusOfAShelvedBook() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, "WANT_TO_READ").then().statusCode(201);

        changeStatus(reader, dune, "READING")
                .then().statusCode(200)
                .body("book.title", equalTo("Dune"))
                .body("status", equalTo("READING"));

        entry(reader, dune)
                .then().statusCode(200)
                .body("status", equalTo("READING"));
    }

    @Test
    void changingTheStatusOfABookNotOnTheShelfIsNotFound() {
        changeStatus(userAccessToken(), bookId(DUNE), "READ")
                .then().statusCode(404)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/shelf-entry-not-found"));
    }

    @Test
    void readersCanRemoveABookFromTheirShelf() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, "DID_NOT_FINISH").then().statusCode(201);

        remove(reader, dune).then().statusCode(204);

        entry(reader, dune).then().statusCode(404);
        shelf(reader, Map.of()).then().statusCode(200).body("content", empty());
        add(reader, dune, "WANT_TO_READ").then().statusCode(201);
    }

    @Test
    void removingABookNotOnTheShelfIsNotFound() {
        remove(userAccessToken(), bookId(DUNE))
                .then().statusCode(404)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/shelf-entry-not-found"));
    }

    @Test
    void theShelfCanBeFilteredByStatusAndPaged() {
        var reader = userAccessToken();
        add(reader, bookId(DUNE), "READ").then().statusCode(201);
        clock.advance(Duration.ofMinutes(1));
        add(reader, bookId(THE_SHINING), "WANT_TO_READ").then().statusCode(201);
        clock.advance(Duration.ofMinutes(1));
        add(reader, bookId(ATOMIC_HABITS), "READ").then().statusCode(201);

        shelf(reader, Map.of("status", "READ", "size", 1))
                .then().statusCode(200)
                .body("content.book.title", contains("Atomic Habits"))
                .body("page.totalElements", equalTo(2))
                .body("page.totalPages", equalTo(2));
        shelf(reader, Map.of("status", "READ", "size", 1, "page", 1))
                .then().statusCode(200)
                .body("content.book.title", contains("Dune"));
        shelf(reader, Map.of("status", "WANT_TO_READ"))
                .then().statusCode(200)
                .body("content.book.title", contains("The Shining"));
        shelf(reader, Map.of())
                .then().statusCode(200)
                .body("content.book.title", contains("Atomic Habits", "The Shining", "Dune"));
    }

    @Test
    void aStatusChangeMovesTheBookToTheTopOfTheShelf() {
        var reader = userAccessToken();
        add(reader, bookId(DUNE), "WANT_TO_READ").then().statusCode(201);
        clock.advance(Duration.ofMinutes(1));
        add(reader, bookId(THE_SHINING), "WANT_TO_READ").then().statusCode(201);
        clock.advance(Duration.ofMinutes(1));

        changeStatus(reader, bookId(DUNE), "READING").then().statusCode(200);

        shelf(reader, Map.of())
                .then().statusCode(200)
                .body("content.book.title", contains("Dune", "The Shining"));
    }

    @Test
    void unknownStatusFilterIsRejected() {
        shelf(userAccessToken(), Map.of("status", "SKIMMED"))
                .then().statusCode(400)
                .contentType("application/problem+json");
    }

    @Test
    void readersCanNeitherSeeNorChangeAnotherReadersShelf() {
        var owner = userAccessToken();
        var other = userAccessToken();
        var dune = bookId(DUNE);
        add(owner, dune, "READING").then().statusCode(201);

        shelf(other, Map.of()).then().statusCode(200).body("content", empty());
        entry(other, dune).then().statusCode(404);
        changeStatus(other, dune, "DID_NOT_FINISH").then().statusCode(404);
        remove(other, dune).then().statusCode(404);

        entry(owner, dune).then().statusCode(200).body("status", equalTo("READING"));
        add(other, dune, "WANT_TO_READ").then().statusCode(201);
        entry(owner, dune).then().statusCode(200).body("status", equalTo("READING"));
    }

    @Test
    void theShelfRequiresAuthentication() {
        given().when().get("/api/v1/me/shelf").then().statusCode(401);
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("bookId", bookId(DUNE), "status", "READ"))
                .when().post("/api/v1/me/shelf")
                .then().statusCode(401);
    }

    private static Response remove(String token, UUID bookId) {
        return given()
                .auth().oauth2(token)
                .when().delete("/api/v1/me/shelf/{bookId}", bookId);
    }

    private static Response changeStatus(String token, UUID bookId, String status) {
        return given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(Map.of("status", status, "totalPages", TOTAL_PAGES))
                .when().patch("/api/v1/me/shelf/{bookId}", bookId);
    }

    private static Response entry(String token, UUID bookId) {
        return given()
                .auth().oauth2(token)
                .when().get("/api/v1/me/shelf/{bookId}", bookId);
    }

    private static Response add(String token, UUID bookId, String status) {
        return given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(Map.of("bookId", bookId, "status", status, "totalPages", TOTAL_PAGES))
                .when().post("/api/v1/me/shelf");
    }

    private static Response shelf(String token, Map<String, ?> query) {
        return given()
                .auth().oauth2(token)
                .queryParams(query)
                .when().get("/api/v1/me/shelf");
    }
}
