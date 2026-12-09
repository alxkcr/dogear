package com.alexkuchar.dogear.tracking;

import com.alexkuchar.dogear.MutableClock;
import com.alexkuchar.dogear.catalog.CatalogApiTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

class ReadingSessionsApiTest extends CatalogApiTest {

    private static final String PROBLEMS = "https://dogear.alexkuchar.com/problems/";
    private static final String DUNE = "/works/OL893414W";
    private static final String THE_SHINING = "/works/OL81633W";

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
    void startingToReadABookOpensASession() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, Map.of("status", "WANT_TO_READ")).then().statusCode(201);

        var before = clock.instant();
        changeStatus(reader, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(200);
        var after = clock.instant();

        var startedAt = sessions(reader, dune)
                .then().statusCode(200)
                .body("page.totalElements", equalTo(1))
                .body("content.outcome", contains("IN_PROGRESS"))
                .body("content[0].totalPages", equalTo(600))
                .body("content[0].currentPage", equalTo(0))
                .body("content[0].percentage", equalTo(0))
                .body("content[0].endedAt", nullValue())
                .body("content[0].lastReadAt", nullValue())
                .extract().jsonPath().getString("content[0].startedAt");
        assertThat(Instant.parse(startedAt)).isBetween(before.truncatedTo(ChronoUnit.MICROS), after);
    }

    @Test
    void addingABookAsReadingOpensASession() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);

        add(reader, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);

        sessions(reader, dune)
                .then().statusCode(200)
                .body("content.outcome", contains("IN_PROGRESS"))
                .body("content.totalPages", contains(600));
    }

    @Test
    void finishingABookClosesTheSessionAsFinished() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);
        clock.advance(Duration.ofMinutes(3));

        changeStatus(reader, dune, Map.of("status", "READ")).then().statusCode(200);

        var session = sessions(reader, dune)
                .then().statusCode(200)
                .body("content.outcome", contains("FINISHED"))
                .extract().jsonPath();
        assertThat(Duration.between(Instant.parse(session.getString("content[0].startedAt")),
                Instant.parse(session.getString("content[0].endedAt")))).isGreaterThanOrEqualTo(Duration.ofMinutes(3));
    }

    @Test
    void notFinishingABookClosesTheSessionAsAbandoned() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);

        changeStatus(reader, dune, Map.of("status", "DID_NOT_FINISH")).then().statusCode(200);

        sessions(reader, dune)
                .then().statusCode(200)
                .body("content.outcome", contains("ABANDONED"))
                .body("content[0].endedAt", notNullValue());
    }

    @Test
    void markingABookReadWithoutReadingItOpensNoSession() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, Map.of("status", "WANT_TO_READ")).then().statusCode(201);

        changeStatus(reader, dune, Map.of("status", "READ")).then().statusCode(200);

        sessions(reader, dune).then().statusCode(200).body("content", empty());
    }

    @Test
    void aReReadOpensANewSessionAndKeepsTheOldOne() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);
        changeStatus(reader, dune, Map.of("status", "READ")).then().statusCode(200);
        clock.advance(Duration.ofMinutes(5));

        changeStatus(reader, dune, Map.of("status", "READING", "totalPages", 720)).then().statusCode(200);

        sessions(reader, dune)
                .then().statusCode(200)
                .body("content.outcome", contains("IN_PROGRESS", "FINISHED"))
                .body("content.totalPages", contains(720, 600));
    }

    @Test
    void stayingInReadingKeepsTheOpenSession() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);

        changeStatus(reader, dune, Map.of("status", "READING", "totalPages", 720)).then().statusCode(200);

        sessions(reader, dune)
                .then().statusCode(200)
                .body("content.outcome", contains("IN_PROGRESS"))
                .body("content.totalPages", contains(600));
    }

    @Test
    void goingBackToWantToReadAbandonsTheSession() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);

        changeStatus(reader, dune, Map.of("status", "WANT_TO_READ")).then().statusCode(200);
        clock.advance(Duration.ofMinutes(1));
        changeStatus(reader, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(200);

        sessions(reader, dune)
                .then().statusCode(200)
                .body("content.outcome", contains("IN_PROGRESS", "ABANDONED"));
    }

    @Test
    void totalPagesDefaultFromTheChosenEdition() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        var edition = editionWithIsbn("9786064312617");

        add(reader, dune, Map.of("status", "READING", "editionId", edition)).then().statusCode(201);

        sessions(reader, dune)
                .then().statusCode(200)
                .body("content.editionId", contains(edition.toString()))
                .body("content.totalPages", contains(734));
    }

    @Test
    void totalPagesCanOverrideTheEdition() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        var edition = editionWithIsbn("9786064312617");
        add(reader, dune, Map.of("status", "WANT_TO_READ")).then().statusCode(201);

        changeStatus(reader, dune, Map.of("status", "READING", "editionId", edition, "totalPages", 700))
                .then().statusCode(200);

        sessions(reader, dune)
                .then().statusCode(200)
                .body("content.editionId", contains(edition.toString()))
                .body("content.totalPages", contains(700));
    }

    @Test
    void startingWithoutAnyKnownTotalPagesIsRejected() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, Map.of("status", "WANT_TO_READ")).then().statusCode(201);

        changeStatus(reader, dune, Map.of("status", "READING"))
                .then().statusCode(422)
                .contentType("application/problem+json")
                .body("type", equalTo(PROBLEMS + "total-pages-required"));
        changeStatus(reader, dune, Map.of("status", "READING", "editionId", editionWithoutPageCount(dune)))
                .then().statusCode(422)
                .body("type", equalTo(PROBLEMS + "total-pages-required"));
        add(reader, bookId(THE_SHINING), Map.of("status", "READING"))
                .then().statusCode(422)
                .body("type", equalTo(PROBLEMS + "total-pages-required"));

        entry(reader, dune).then().statusCode(200).body("status", equalTo("WANT_TO_READ"));
        entry(reader, bookId(THE_SHINING)).then().statusCode(404);
        sessions(reader, dune).then().statusCode(200).body("content", empty());
    }

    @Test
    void anEditionWithANonPositivePageCountGivesNoTotal() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        var edition = editionWithoutPageCount(dune);
        jdbc.sql("UPDATE editions SET page_count = 0 WHERE id = ?").param(edition).update();
        try {
            add(reader, dune, Map.of("status", "READING", "editionId", edition))
                    .then().statusCode(422)
                    .body("type", equalTo(PROBLEMS + "total-pages-required"));
        } finally {
            jdbc.sql("UPDATE editions SET page_count = NULL WHERE id = ?").param(edition).update();
        }
    }

    @Test
    void anEditionOfAnotherBookIsNotFound() {
        add(userAccessToken(), bookId(THE_SHINING),
                Map.of("status", "READING", "editionId", editionWithIsbn("9786064312617")))
                .then().statusCode(404)
                .contentType("application/problem+json")
                .body("type", equalTo(PROBLEMS + "edition-not-found"));
    }

    @Test
    void nonPositiveTotalPagesAreRejected() {
        add(userAccessToken(), bookId(DUNE), Map.of("status", "READING", "totalPages", 0))
                .then().statusCode(400)
                .contentType("application/problem+json");
    }

    @Test
    void sessionsOfABookNotOnTheShelfAreNotFound() {
        var owner = userAccessToken();
        var dune = bookId(DUNE);
        add(owner, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);

        sessions(userAccessToken(), dune)
                .then().statusCode(404)
                .contentType("application/problem+json")
                .body("type", equalTo(PROBLEMS + "shelf-entry-not-found"));
    }

    @Test
    void removingAShelfEntryDeletesItsSessions() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);
        recordProgress(reader, dune, 120).then().statusCode(201);
        changeStatus(reader, dune, Map.of("status", "READ")).then().statusCode(200);

        remove(reader, dune).then().statusCode(204);
        add(reader, dune, Map.of("status", "WANT_TO_READ")).then().statusCode(201);

        sessions(reader, dune).then().statusCode(200).body("content", empty());
    }

    @Test
    void readersRecordTheirCurrentPageAndSeeThePercentage() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, Map.of("status", "READING", "totalPages", 412)).then().statusCode(201);

        recordProgress(reader, dune, 103)
                .then().statusCode(201)
                .body("currentPage", equalTo(103))
                .body("totalPages", equalTo(412))
                .body("percentage", equalTo(25))
                .body("lastReadAt", notNullValue());

        sessions(reader, dune)
                .then().statusCode(200)
                .body("content.currentPage", contains(103))
                .body("content.percentage", contains(25));
    }

    @Test
    void everyProgressUpdateIsKept() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);
        recordProgress(reader, dune, 50).then().statusCode(201);
        recordProgress(reader, dune, 120).then().statusCode(201);
        recordProgress(reader, dune, 90).then().statusCode(201);
        var session = sessionId(reader, dune);

        progressHistory(reader, dune, session)
                .then().statusCode(200)
                .body("content.page", contains(90, 120, 50))
                .body("page.totalElements", equalTo(3));
        sessions(reader, dune).then().statusCode(200).body("content.currentPage", contains(90));
    }

    @Test
    void progressBeyondTheTotalPagesIsRejected() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);

        recordProgress(reader, dune, 600).then().statusCode(201);
        recordProgress(reader, dune, 601)
                .then().statusCode(422)
                .contentType("application/problem+json")
                .body("type", equalTo(PROBLEMS + "page-beyond-total"));
        recordProgress(reader, dune, -1)
                .then().statusCode(400)
                .contentType("application/problem+json");

        sessions(reader, dune).then().statusCode(200).body("content.currentPage", contains(600));
    }

    @Test
    void progressNeedsAnOpenSession() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);
        changeStatus(reader, dune, Map.of("status", "READ")).then().statusCode(200);

        recordProgress(reader, dune, 10)
                .then().statusCode(409)
                .contentType("application/problem+json")
                .body("type", equalTo(PROBLEMS + "no-open-session"));
        recordProgress(userAccessToken(), dune, 10)
                .then().statusCode(404)
                .body("type", equalTo(PROBLEMS + "shelf-entry-not-found"));
    }

    @Test
    void theTotalPagesOfASessionCanBeChangedLater() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);
        recordProgress(reader, dune, 367).then().statusCode(201);
        var session = sessionId(reader, dune);
        var edition = editionWithIsbn("9786064312617");

        changePageCount(reader, dune, session, Map.of("editionId", edition))
                .then().statusCode(200)
                .body("editionId", equalTo(edition.toString()))
                .body("totalPages", equalTo(734))
                .body("currentPage", equalTo(367))
                .body("percentage", equalTo(50));
        changePageCount(reader, dune, session, Map.of("totalPages", 367))
                .then().statusCode(200)
                .body("editionId", nullValue())
                .body("percentage", equalTo(100));
    }

    @Test
    void theTotalPagesCannotDropBelowTheProgress() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        add(reader, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);
        recordProgress(reader, dune, 300).then().statusCode(201);
        var session = sessionId(reader, dune);

        changePageCount(reader, dune, session, Map.of("totalPages", 299))
                .then().statusCode(422)
                .body("type", equalTo(PROBLEMS + "page-beyond-total"));
        changePageCount(reader, dune, session, Map.of())
                .then().statusCode(422)
                .body("type", equalTo(PROBLEMS + "total-pages-required"));

        sessions(reader, dune).then().statusCode(200).body("content.totalPages", contains(600));
    }

    @Test
    void anotherReadersSessionIsNotFound() {
        var owner = userAccessToken();
        var other = userAccessToken();
        var dune = bookId(DUNE);
        add(owner, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);
        add(other, dune, Map.of("status", "READING", "totalPages", 600)).then().statusCode(201);
        var session = sessionId(owner, dune);

        changePageCount(other, dune, session, Map.of("totalPages", 10))
                .then().statusCode(404)
                .contentType("application/problem+json")
                .body("type", equalTo(PROBLEMS + "reading-session-not-found"));
        progressHistory(other, dune, session)
                .then().statusCode(404)
                .body("type", equalTo(PROBLEMS + "reading-session-not-found"));
    }

    @Test
    void sessionsRequireAuthentication() {
        var dune = bookId(DUNE);
        given().when().get("/api/v1/me/shelf/{bookId}/sessions", dune).then().statusCode(401);
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("currentPage", 1))
                .when().post("/api/v1/me/shelf/{bookId}/progress", dune)
                .then().statusCode(401);
    }

    private static UUID sessionId(String token, UUID bookId) {
        return UUID.fromString(sessions(token, bookId).then().statusCode(200)
                .extract().jsonPath().getString("content[0].id"));
    }

    private static Response changePageCount(String token, UUID bookId, UUID sessionId, Map<String, ?> body) {
        return given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(body)
                .when().patch("/api/v1/me/shelf/{bookId}/sessions/{sessionId}", bookId, sessionId);
    }

    private static Response progressHistory(String token, UUID bookId, UUID sessionId) {
        return given()
                .auth().oauth2(token)
                .when().get("/api/v1/me/shelf/{bookId}/sessions/{sessionId}/progress", bookId, sessionId);
    }

    private UUID editionWithIsbn(String isbn13) {
        return jdbc.sql("SELECT id FROM editions WHERE isbn_13 = ?").param(isbn13).query(UUID.class).single();
    }

    private UUID editionWithoutPageCount(UUID bookId) {
        return jdbc.sql("SELECT id FROM editions WHERE book_id = ? AND page_count IS NULL LIMIT 1")
                .param(bookId).query(UUID.class).single();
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

    private static Response entry(String token, UUID bookId) {
        return given()
                .auth().oauth2(token)
                .when().get("/api/v1/me/shelf/{bookId}", bookId);
    }

    private static Response remove(String token, UUID bookId) {
        return given()
                .auth().oauth2(token)
                .when().delete("/api/v1/me/shelf/{bookId}", bookId);
    }

    private static Response sessions(String token, UUID bookId) {
        return given()
                .auth().oauth2(token)
                .when().get("/api/v1/me/shelf/{bookId}/sessions", bookId);
    }

    private static Response recordProgress(String token, UUID bookId, int currentPage) {
        return given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(Map.of("currentPage", currentPage))
                .when().post("/api/v1/me/shelf/{bookId}/progress", bookId);
    }
}
