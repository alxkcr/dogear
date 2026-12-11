package com.alexkuchar.dogear.search;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.catalog.OpenLibraryDumpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.restassured.path.json.JsonPath;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import static com.alexkuchar.dogear.catalog.OpenLibraryDumpServer.SEARCH;
import static com.alexkuchar.dogear.catalog.OpenLibraryDumpServer.SERVER;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;

@Import(OpenLibraryDumpServer.class)
class OpenLibrarySearchApiTest extends ApiTest {

    private static String admin;
    private static String reader;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private ElasticsearchClient elasticsearch;

    @Autowired
    private CircuitBreaker openLibraryCircuitBreaker;

    @BeforeEach
    void importCatalogOnce() {
        if (admin == null) {
            admin = adminAccessToken();
            reader = userAccessToken();
            var importId = given()
                    .auth().oauth2(admin)
                    .when().post("/api/v1/admin/catalog-import")
                    .then().statusCode(202)
                    .extract().jsonPath().getLong("id");
            await().atMost(Duration.ofSeconds(90)).pollInterval(Duration.ofMillis(200))
                    .until(() -> given()
                            .auth().oauth2(admin)
                            .when().get("/api/v1/admin/jobs/{id}", importId)
                            .then().statusCode(200)
                            .extract().jsonPath().getString("status"), status -> status.equals("COMPLETED"));
            await().atMost(Duration.ofSeconds(90)).pollInterval(Duration.ofMillis(200))
                    .until(() -> reindexesCompletedAfter(importId), completed -> completed > 0);
            await().atMost(Duration.ofSeconds(60)).pollInterval(Duration.ofMillis(500))
                    .until(() -> search(Map.of("q", "Dune")).getList("content.title"), titles -> titles.contains("Dune"));
        }
        SERVER.resetRequests();
    }

    private long reindexesCompletedAfter(long importId) {
        return jdbc.sql("""
                        SELECT count(*) FROM batch_job_execution e
                        JOIN batch_job_instance i ON i.job_instance_id = e.job_instance_id
                        WHERE i.job_name = 'searchReindex' AND e.status = 'COMPLETED'
                          AND e.create_time > (SELECT create_time FROM batch_job_execution WHERE job_execution_id = :id)""")
                .param("id", importId)
                .query(Long.class).single();
    }

    @AfterEach
    void forgetFetchedBooks() throws IOException {
        for (var id : jdbc.sql("SELECT id FROM books WHERE open_library_key LIKE '/works/OL9997%'")
                .query(String.class).list()) {
            await().atMost(Duration.ofSeconds(10)).ignoreExceptions()
                    .until(() -> elasticsearch.delete(request -> request.index(BookIndex.ALIAS).id(id)) != null);
        }
        elasticsearch.indices().refresh(request -> request.index(BookIndex.ALIAS));
        jdbc.sql("DELETE FROM books WHERE open_library_key LIKE '/works/OL9997%'").update();
        jdbc.sql("DELETE FROM authors WHERE open_library_key LIKE '/authors/OL9997%'").update();
        OpenLibraryDumpServer.restore();
        openLibraryCircuitBreaker.reset();
    }

    @Test
    void searchAnswersFromTheCatalogAloneAndNeverAsksOpenLibrary() {
        OpenLibraryDumpServer.serveSearch("search-kraniche.json");

        var result = search(Map.of("q", "kraniche"));

        assertThat(result.<String>getList("content.source")).doesNotContain("openlibrary");
        assertThat(openLibrarySearches()).isZero();
    }

    @Test
    void withoutRelevantLocalHitsOpenLibraryResultsAreOffered() {
        OpenLibraryDumpServer.serveSearch("search-kraniche.json");

        var result = searchOpenLibrary(Map.of("q", "kraniche"));

        List<Map<String, Object>> content = result.getList("content");
        assertThat(content).extracting(hit -> hit.get("openLibraryKey"))
                .containsExactly("/works/OL9997001W", "/works/OL9997002W");
        assertThat(result.<String>getList("content.source")).containsOnly("openlibrary");
        assertThat(content.getFirst())
                .containsEntry("id", null)
                .containsEntry("title", "Das Flüstern der Kraniche")
                .containsEntry("firstPublishYear", 2016)
                .containsEntry("languages", List.of("ger", "eng"));
        assertThat(result.<String>getList("content.find { it.openLibraryKey == '/works/OL9997002W' }.authors.name"))
                .containsExactly("Jakub Wierzba", "Ola Lind");
        assertThat(result.getInt("page.totalElements")).isEqualTo(2);
    }

    @Test
    void relevantLocalHitsLeaveOpenLibraryAlone() {
        OpenLibraryDumpServer.serveSearch("search-kraniche.json");

        var result = searchOpenLibrary(Map.of("q", "harry potter"));

        assertThat(result.<Object>getList("content")).isEmpty();
        assertThat(result.getInt("page.totalElements")).isZero();
        assertThat(openLibrarySearches()).isZero();
    }

    @Test
    void aTypoOrAnUnfinishedWordStillFindsTheLocalBook() {
        OpenLibraryDumpServer.serveSearch("search-kraniche.json");

        searchOpenLibrary(Map.of("q", "hary pott"));

        assertThat(openLibrarySearches()).isZero();
    }

    @Test
    void theLanguageFilterIsPassedOnToOpenLibrary() {
        OpenLibraryDumpServer.serveSearch("search-kraniche.json");

        searchOpenLibrary(Map.of("q", "kraniche", "language", "ger"));

        assertThat(SERVER.countRequestsMatching(getRequestedFor(urlPathEqualTo(SEARCH))
                .withQueryParam("q", equalTo("kraniche"))
                .withQueryParam("language", equalTo("ger")).build()).getCount()).isEqualTo(1);
    }

    @Test
    void repeatedSearchesAreAnsweredFromTheCache() {
        OpenLibraryDumpServer.serveSearch("search-kraniche.json");

        var first = searchOpenLibrary(Map.of("q", "kraniche"));
        var second = searchOpenLibrary(Map.of("q", "  Kraniche "));

        assertThat(second.<String>getList("content.openLibraryKey"))
                .isEqualTo(first.<String>getList("content.openLibraryKey"))
                .isNotEmpty();
        assertThat(openLibrarySearches()).isEqualTo(1);
    }

    @Test
    void aQueryIsRequired() {
        given()
                .auth().oauth2(reader)
                .queryParam("q", " ")
                .when().get("/api/v1/books/search/open-library")
                .then().statusCode(400)
                .contentType("application/problem+json");
    }

    @Test
    void openingAnOpenLibraryResultPersistsItAsADogearBook() {
        serveKranicheWork();
        var key = searchOpenLibrary(Map.of("q", "kraniche"))
                .getString("content.find { it.source == 'openlibrary' }.openLibraryKey");

        String bookId = given()
                .auth().oauth2(reader)
                .when().get("/api/v1/books/open-library" + key)
                .then().statusCode(200)
                .body("openLibraryKey", is("/works/OL9997001W"))
                .body("title", is("Das Flüstern der Kraniche"))
                .body("description", is("A birdwatcher follows the cranes south across Europe."))
                .body("firstPublishYear", is(2016))
                .body("authors[0].name", is("Henrike Moosbrugger"))
                .body("genres", hasItem("FANTASY"))
                .extract().path("id");

        given()
                .auth().oauth2(reader)
                .when().get("/api/v1/books/{id}", bookId)
                .then().statusCode(200)
                .body("title", is("Das Flüstern der Kraniche"));
        given()
                .auth().oauth2(reader)
                .when().get("/api/v1/books/open-library" + key)
                .then().statusCode(200)
                .body("id", is(bookId));
        assertThat(SERVER.countRequestsMatching(getRequestedFor(urlPathEqualTo(key + ".json")).build()).getCount())
                .isEqualTo(1);
    }

    @Test
    void anOpenedBookIsFoundLocallyAndOpenLibraryIsNoLongerAsked() {
        var bookId = openKranicheLocally();

        var local = search(Map.of("q", "kraniche"));
        var openLibrary = searchOpenLibrary(Map.of("q", "kraniche"));

        assertThat(local.getString("content.find { it.id == '" + bookId + "' }.source")).isEqualTo("dogear");
        assertThat(openLibrary.<Object>getList("content")).isEmpty();
        assertThat(openLibrarySearches()).isZero();
    }

    @Test
    void booksDogearAlreadyHasAreLeftOutOfOpenLibraryResults() {
        openKranicheLocally();

        var result = searchOpenLibrary(Map.of("q", "kraniche", "language", "ger"));

        assertThat(result.<String>getList("content.openLibraryKey")).containsExactly("/works/OL9997002W");
    }

    @Test
    void aWorkOpenLibraryDoesNotKnowIsNotFound() {
        given()
                .auth().oauth2(reader)
                .when().get("/api/v1/books/open-library/works/OL9997404W")
                .then().statusCode(404)
                .contentType("application/problem+json");
    }

    @Test
    void anOpenLibraryKeyThatIsNoWorkKeyIsRejected() {
        given()
                .auth().oauth2(reader)
                .when().get("/api/v1/books/open-library/works/OL123M")
                .then().statusCode(400)
                .contentType("application/problem+json");
    }

    @Test
    void openingAResultWhileOpenLibraryFailsIsUnavailable() {
        SERVER.stubFor(get(urlPathEqualTo("/works/OL9997001W.json")).willReturn(aResponse().withStatus(500)));

        given()
                .auth().oauth2(reader)
                .when().get("/api/v1/books/open-library/works/OL9997001W")
                .then().statusCode(503)
                .body("type", is("https://api.usedogear.com/problems/open-library-unavailable"));
    }

    @Test
    void aFailingOpenLibraryAnswersNoResults() {
        SERVER.stubFor(get(urlPathEqualTo(SEARCH)).willReturn(aResponse().withStatus(500)));

        var result = searchOpenLibrary(Map.of("q", "kraniche"));

        assertThat(result.<Object>getList("content")).isEmpty();
        assertThat(openLibrarySearches()).isEqualTo(1);
    }

    @Test
    void aFailedOpenLibrarySearchIsNotCached() {
        SERVER.stubFor(get(urlPathEqualTo(SEARCH)).willReturn(aResponse().withStatus(500)));
        searchOpenLibrary(Map.of("q", "kraniche"));
        OpenLibraryDumpServer.serveSearch("search-kraniche.json");

        var result = searchOpenLibrary(Map.of("q", "kraniche"));

        assertThat(result.<String>getList("content.openLibraryKey")).hasSize(2);
    }

    @Test
    void aSlowOpenLibraryAnswersNoResults() {
        SERVER.stubFor(get(urlPathEqualTo(SEARCH)).willReturn(aResponse().withStatus(200).withFixedDelay(3_000)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"docs\": [{\"key\": \"/works/OL9997002W\", \"title\": \"Kraniche über der Oder\"}]}")));

        var result = searchOpenLibrary(Map.of("q", "kraniche"));

        assertThat(result.<Object>getList("content")).isEmpty();
    }

    @Test
    void anOpenBreakerSkipsOpenLibrary() {
        OpenLibraryDumpServer.serveSearch("search-kraniche.json");
        openLibraryCircuitBreaker.transitionToOpenState();

        var result = searchOpenLibrary(Map.of("q", "kraniche"));

        assertThat(result.<Object>getList("content")).isEmpty();
        assertThat(openLibrarySearches()).isZero();
    }

    private static String openKranicheLocally() {
        serveKranicheWork();
        String bookId = given()
                .auth().oauth2(reader)
                .when().get("/api/v1/books/open-library/works/OL9997001W")
                .then().statusCode(200)
                .extract().path("id");
        await().atMost(Duration.ofSeconds(30)).pollInterval(Duration.ofMillis(200))
                .until(() -> search(Map.of("q", "kraniche")), found -> found.getList("content.id").contains(bookId));
        SERVER.resetRequests();
        return bookId;
    }

    private static void serveKranicheWork() {
        OpenLibraryDumpServer.serveSearch("search-kraniche.json");
        OpenLibraryDumpServer.serveRecord("/works/OL9997001W.json", "work-OL9997001W.json");
        OpenLibraryDumpServer.serveRecord("/authors/OL9997001A.json", "author-OL9997001A.json");
    }

    private static JsonPath search(Map<String, ?> params) {
        return given()
                .auth().oauth2(reader)
                .queryParams(params)
                .when().get("/api/v1/books/search")
                .then().statusCode(200)
                .extract().jsonPath();
    }

    private static JsonPath searchOpenLibrary(Map<String, ?> params) {
        return given()
                .auth().oauth2(reader)
                .queryParams(params)
                .when().get("/api/v1/books/search/open-library")
                .then().statusCode(200)
                .extract().jsonPath();
    }

    private static int openLibrarySearches() {
        return SERVER.countRequestsMatching(getRequestedFor(urlPathEqualTo(SEARCH)).build()).getCount();
    }
}
