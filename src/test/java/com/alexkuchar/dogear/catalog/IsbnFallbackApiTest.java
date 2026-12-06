package com.alexkuchar.dogear.catalog;

import com.alexkuchar.dogear.covers.CoversApiServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;

import static com.alexkuchar.dogear.catalog.OpenLibraryDumpServer.SERVER;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;

class IsbnFallbackApiTest extends CatalogApiTest {

    private static final String UNAVAILABLE = "https://dogear.alexkuchar.com/problems/open-library-unavailable";
    private static final String USER_AGENT = "dogear/1.0 (dogear@alexkuchar.com)";

    @Autowired
    private PublishedBookEvents events;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private CircuitBreaker openLibraryCircuitBreaker;

    @AfterEach
    void forgetFetchedRecords() {
        jdbc.sql("DELETE FROM books WHERE open_library_key LIKE '/works/OL9999%'").update();
        jdbc.sql("DELETE FROM authors WHERE open_library_key LIKE '/authors/OL9999%'").update();
        events.clear();
        openLibraryCircuitBreaker.reset();
    }

    @Test
    void anUnknownIsbnIsFetchedFromOpenLibraryPersistedAndThenServedLocally() {
        serveOpenLibraryRecords();

        String bookId = given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/isbn/{isbn}", "3-16-148410-X")
                .then().statusCode(200)
                .body("isbn", equalTo("9783161484100"))
                .body("edition.openLibraryKey", equalTo("/books/OL9999001M"))
                .body("edition.isbn13", equalTo("9783161484100"))
                .body("edition.publisher", equalTo("Mohr Siebeck"))
                .body("edition.language", equalTo("ger"))
                .body("edition.publishDate", equalTo("March 2019"))
                .body("edition.pageCount", equalTo(312))
                .body("book.openLibraryKey", equalTo("/works/OL9999001W"))
                .body("book.title", equalTo("Die Vermessung der Stille"))
                .body("book.description", equalTo("A cartographer maps the quiet places of the Alps."))
                .body("book.firstPublishYear", equalTo(2018))
                .body("book.authors[0].name", equalTo("Lena Brandt"))
                .body("book.genres[0]", equalTo("SCIENCE_FICTION"))
                .extract().path("book.id");

        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/{id}", bookId)
                .then().statusCode(200)
                .body("title", equalTo("Die Vermessung der Stille"));
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/isbn/{isbn}", "9783161484100")
                .then().statusCode(200)
                .body("book.id", equalTo(bookId));

        assertThat(requests("/isbn/9783161484100.json")).isEqualTo(1);
        assertThat(OpenLibraryDumpServer.userAgents(SERVER)).containsExactly(USER_AGENT);
        assertThat(events.forBook("/works/OL9999001W"))
                .containsExactly(new BookPersisted(UUID.fromString(bookId), "/works/OL9999001W"));
    }

    @Test
    void aBookPersistedOnDemandGetsItsCover() {
        serveOpenLibraryRecords();
        CoversApiServer.serveCover(12345678);

        String bookId = given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/isbn/{isbn}", "9783161484100")
                .then().statusCode(200)
                .extract().path("book.id");

        var reader = userAccessToken();
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> given()
                .auth().oauth2(reader)
                .when().get("/api/v1/books/{id}", bookId)
                .then().statusCode(200)
                .body("cover.medium", endsWith("/12345678-M.jpg"))
                .body("cover.large", endsWith("/12345678-L.jpg")));
    }

    @Test
    void anotherEditionOfAFetchedWorkJoinsTheSameBook() {
        serveOpenLibraryRecords();
        String bookId = given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/isbn/{isbn}", "9783161484100")
                .then().statusCode(200)
                .extract().path("book.id");

        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/isbn/{isbn}", "9783161484117")
                .then().statusCode(200)
                .body("edition.openLibraryKey", equalTo("/books/OL9999002M"))
                .body("edition.publisher", equalTo("Suhrkamp"))
                .body("book.id", equalTo(bookId));

        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/{id}/editions", bookId)
                .then().statusCode(200)
                .body("content.openLibraryKey", contains("/books/OL9999001M", "/books/OL9999002M"));
        assertThat(events.forBook("/works/OL9999001W")).hasSize(1);
    }

    @Test
    void aRedirectedWorkIsStoredUnderItsTargetKey() {
        serveOpenLibraryRecords();
        SERVER.stubFor(get(urlPathEqualTo("/isbn/9783161484124.json"))
                .willReturn(aResponse().withStatus(302).withHeader("Location", "/books/OL9999003M.json")));
        serveJson("/books/OL9999003M.json", "edition-OL9999003M.json");
        serveJson("/works/OL9999009W.json", "work-OL9999009W.json");

        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/isbn/{isbn}", "9783161484124")
                .then().statusCode(200)
                .body("edition.openLibraryKey", equalTo("/books/OL9999003M"))
                .body("book.openLibraryKey", equalTo("/works/OL9999001W"))
                .body("book.title", equalTo("Die Vermessung der Stille"));
    }

    @Test
    void anIsbnOpenLibraryDoesNotKnowIsNotFound() {
        SERVER.stubFor(get(urlPathEqualTo("/isbn/9780306406157.json")).willReturn(aResponse().withStatus(404)));

        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/isbn/{isbn}", "9780306406157")
                .then().statusCode(404)
                .contentType("application/problem+json");

        assertThat(requests("/isbn/9780306406157.json")).isEqualTo(1);
    }

    @Test
    void aSlowOpenLibraryMakesTheLookupUnavailable() {
        SERVER.stubFor(get(urlPathEqualTo("/isbn/9780306406157.json"))
                .willReturn(aResponse().withStatus(200).withFixedDelay(3_000).withBody("{}")));

        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/isbn/{isbn}", "9780306406157")
                .then().statusCode(503)
                .contentType("application/problem+json")
                .body("type", equalTo(UNAVAILABLE))
                .body("title", equalTo("Open Library unavailable"))
                .body("status", equalTo(503));
    }

    @Test
    void aFailingOpenLibraryMakesTheLookupUnavailable() {
        SERVER.stubFor(get(urlPathEqualTo("/isbn/9780306406157.json")).willReturn(aResponse().withStatus(500)));

        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/isbn/{isbn}", "9780306406157")
                .then().statusCode(503)
                .body("type", equalTo(UNAVAILABLE));
    }

    @Test
    void repeatedFailuresOpenTheBreakerAndLaterLookupsSkipOpenLibrary() {
        SERVER.stubFor(get(urlPathEqualTo("/isbn/9780306406157.json")).willReturn(aResponse().withStatus(500)));
        for (var attempt = 0; attempt < 5; attempt++) {
            given()
                    .auth().oauth2(userAccessToken())
                    .when().get("/api/v1/books/isbn/{isbn}", "9780306406157")
                    .then().statusCode(503);
        }
        serveOpenLibraryRecords();

        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/isbn/{isbn}", "9783161484100")
                .then().statusCode(503)
                .contentType("application/problem+json")
                .body("type", equalTo(UNAVAILABLE));

        assertThat(requests("/isbn/9783161484100.json")).isZero();
    }

    private static void serveOpenLibraryRecords() {
        SERVER.stubFor(get(urlPathEqualTo("/isbn/9783161484100.json"))
                .willReturn(aResponse().withStatus(302).withHeader("Location", "/books/OL9999001M.json")));
        SERVER.stubFor(get(urlPathEqualTo("/isbn/9783161484117.json"))
                .willReturn(aResponse().withStatus(302).withHeader("Location", "/books/OL9999002M.json")));
        serveJson("/books/OL9999001M.json", "edition-OL9999001M.json");
        serveJson("/books/OL9999002M.json", "edition-OL9999002M.json");
        serveJson("/works/OL9999001W.json", "work-OL9999001W.json");
        serveJson("/authors/OL9999001A.json", "author-OL9999001A.json");
    }

    private static void serveJson(String path, String fixture) {
        SERVER.stubFor(get(urlPathEqualTo(path)).willReturn(aResponse().withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody(json(fixture))));
    }

    private static String json(String fixture) {
        try (var in = new ClassPathResource("openlibrary/api/" + fixture).getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static int requests(String path) {
        return SERVER.countRequestsMatching(getRequestedFor(urlPathEqualTo(path)).build()).getCount();
    }
}
