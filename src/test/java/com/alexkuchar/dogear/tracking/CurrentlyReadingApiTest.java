package com.alexkuchar.dogear.tracking;

import com.alexkuchar.dogear.MutableClock;
import com.alexkuchar.dogear.catalog.CatalogApiTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

class CurrentlyReadingApiTest extends CatalogApiTest {

    private static final String DUNE = "/works/OL893414W";
    private static final String THE_SHINING = "/works/OL81633W";
    private static final String ATOMIC_HABITS = "/works/OL17930368W";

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

    @AfterEach
    void removeCovers() {
        jdbc.sql("DELETE FROM covers").update();
    }

    private boolean catalogImported() {
        return jdbc.sql("""
                SELECT count(*) FROM batch_job_execution e
                JOIN batch_job_instance i ON i.job_instance_id = e.job_instance_id
                WHERE i.job_name = 'catalogImport' AND e.status = 'COMPLETED'
                """).query(Long.class).single() > 0;
    }

    @Test
    void nothingBeingReadIsAnEmptyList() {
        var reader = userAccessToken();
        add(reader, bookId(DUNE), Map.of("status", "WANT_TO_READ")).then().statusCode(201);
        add(reader, bookId(THE_SHINING), Map.of("status", "READING", "totalPages", 450)).then().statusCode(201);
        changeStatus(reader, bookId(THE_SHINING), Map.of("status", "READ")).then().statusCode(200);

        currentlyReading(reader).then().statusCode(200).body("$", empty());
    }

    @Test
    void aBookBeingReadShowsItsBookCoverAndProgress() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        storeCover(dune, 8_675_309L);
        add(reader, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);
        var lastReadAt = recordProgress(reader, dune, 150).then().statusCode(201)
                .extract().jsonPath().getString("lastReadAt");

        currentlyReading(reader)
                .then().statusCode(200)
                .body("$", hasSize(1))
                .body("[0].bookId", equalTo(dune.toString()))
                .body("[0].title", equalTo("Dune"))
                .body("[0].authors.name", contains("Frank Herbert"))
                .body("[0].authors[0].id", notNullValue())
                .body("[0].coverUrl", endsWith("/8675309-M.jpg"))
                .body("[0].currentPage", equalTo(150))
                .body("[0].totalPages", equalTo(600))
                .body("[0].percentage", equalTo(25))
                .body("[0].lastReadAt", equalTo(lastReadAt))
                .body("[0].startedAt", notNullValue());
    }

    @Test
    void aBookWithoutProgressOrCoverStartsAtPageZero() {
        var reader = userAccessToken();
        add(reader, bookId(DUNE), Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);

        currentlyReading(reader)
                .then().statusCode(200)
                .body("[0].coverUrl", nullValue())
                .body("[0].currentPage", equalTo(0))
                .body("[0].percentage", equalTo(0))
                .body("[0].lastReadAt", nullValue());
    }

    @Test
    void booksAreOrderedByMostRecentActivity() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        var shining = bookId(THE_SHINING);
        var atomicHabits = bookId(ATOMIC_HABITS);
        add(reader, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);
        clock.advance(Duration.ofMinutes(1));
        add(reader, shining, Map.of("status", "READING", "totalPages", 450)).then().statusCode(201);
        clock.advance(Duration.ofMinutes(1));
        add(reader, atomicHabits, Map.of("status", "READING", "totalPages", 270)).then().statusCode(201);
        clock.advance(Duration.ofMinutes(1));
        recordProgress(reader, dune, 40).then().statusCode(201);

        currentlyReading(reader)
                .then().statusCode(200)
                .body("bookId", contains(dune.toString(), atomicHabits.toString(), shining.toString()));

        clock.advance(Duration.ofMinutes(1));
        recordProgress(reader, shining, 10).then().statusCode(201);

        currentlyReading(reader)
                .then().statusCode(200)
                .body("bookId", contains(shining.toString(), dune.toString(), atomicHabits.toString()));
    }

    @Test
    void onlyTheReadersOwnBooksAreListed() {
        var reader = userAccessToken();
        var someoneElse = userAccessToken();
        add(someoneElse, bookId(DUNE), Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);

        currentlyReading(reader).then().statusCode(200).body("$", empty());
    }

    @Test
    void currentlyReadingNeedsAuthentication() {
        given().when().get("/api/v1/me/reading").then().statusCode(401);
    }

    private void storeCover(UUID bookId, long coverId) {
        jdbc.sql("""
                INSERT INTO covers (book_id, cover_id, status, updated_at) VALUES (?, ?, 'STORED', now())
                ON CONFLICT (book_id) DO UPDATE SET cover_id = EXCLUDED.cover_id, status = 'STORED'
                """).params(bookId, coverId).update();
    }

    private static Response currentlyReading(String token) {
        return given()
                .auth().oauth2(token)
                .when().get("/api/v1/me/reading");
    }

    private static Response add(String token, UUID bookId, Map<String, ?> body) {
        var request = new HashMap<String, Object>(body);
        request.put("bookId", bookId);
        return given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(request)
                .when().post("/api/v1/me/shelf");
    }

    private static Response changeStatus(String token, UUID bookId, Map<String, ?> body) {
        return given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(body)
                .when().patch("/api/v1/me/shelf/{bookId}", bookId);
    }

    private static Response recordProgress(String token, UUID bookId, int currentPage) {
        return given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(Map.of("currentPage", currentPage))
                .when().post("/api/v1/me/shelf/{bookId}/progress", bookId);
    }
}
