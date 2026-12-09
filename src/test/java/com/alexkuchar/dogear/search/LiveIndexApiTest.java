package com.alexkuchar.dogear.search;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.TestcontainersConfiguration;
import com.alexkuchar.dogear.catalog.OpenLibraryDumpServer;
import io.restassured.path.json.JsonPath;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@Import(OpenLibraryDumpServer.class)
@TestPropertySource(properties = {"dogear.events.retry-interval=500ms", "spring.elasticsearch.socket-timeout=2s"})
class LiveIndexApiTest extends ApiTest {

    private static final String GERMAN_ISBN = "9799999000016";
    private static final String FRENCH_ISBN = "9799999000023";
    private static final String BUILDING_INDEX = BookIndex.INDEX_PREFIX + "test-build";

    private static String admin;
    private static String reader;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private BookIndex bookIndex;

    @Autowired
    private ElasticsearchClient elasticsearch;

    @BeforeEach
    void buildIndexOnce() {
        if (admin == null) {
            admin = adminAccessToken();
            reader = userAccessToken();
            var id = await().atMost(Duration.ofSeconds(60)).pollInterval(Duration.ofMillis(500))
                    .until(() -> given()
                            .auth().oauth2(admin)
                            .when().post("/api/v1/admin/search-reindex")
                            .then().extract().response(), response -> response.statusCode() == 202)
                    .jsonPath().getLong("id");
            await().atMost(Duration.ofSeconds(90)).pollInterval(Duration.ofMillis(200))
                    .until(() -> given()
                            .auth().oauth2(admin)
                            .when().get("/api/v1/admin/jobs/{id}", id)
                            .then().statusCode(200)
                            .extract().jsonPath().getString("status"), status -> status.equals("COMPLETED"));
        }
        serveOpenLibraryRecords();
    }

    @AfterEach
    void forgetFetchedBook() throws IOException {
        elasticsearch.indices().delete(request -> request.index(BUILDING_INDEX).ignoreUnavailable(true));
        jdbc.sql("DELETE FROM books WHERE open_library_key LIKE '/works/OL9998%'").update();
        jdbc.sql("DELETE FROM authors WHERE open_library_key LIKE '/authors/OL9998%'").update();
    }

    @Test
    void aBookImportedOnDemandBecomesSearchable() {
        var bookId = lookUpIsbn(GERMAN_ISBN);

        var result = awaitSearch(Map.of("q", "gedachtnis gletscher"),
                found -> found.getList("content.id").contains(bookId));

        assertThat(result.getString("content.find { it.id == '" + bookId + "' }.authors[0].name"))
                .isEqualTo("Mirela Quastoff");
    }

    @Test
    void anotherEditionImportedOnDemandUpdatesTheIndexedBook() {
        var bookId = lookUpIsbn(GERMAN_ISBN);
        awaitSearch(Map.of("q", "gletscher"), found -> found.getList("content.id").contains(bookId));

        lookUpIsbn(FRENCH_ISBN);

        awaitSearch(Map.of("q", "gletscher", "language", "fre"),
                found -> found.getList("content.id").contains(bookId));
    }

    @Test
    void aBookImportedWhileElasticsearchIsDownIsIndexedOnceItIsBack() {
        String bookId;
        TestcontainersConfiguration.pauseElasticsearch();
        try {
            bookId = lookUpIsbn(GERMAN_ISBN);
            await().atMost(Duration.ofSeconds(30)).pollInterval(Duration.ofMillis(200))
                    .until(this::failedDeliveries, count -> count > 0);
        } finally {
            TestcontainersConfiguration.unpauseElasticsearch();
        }

        awaitSearch(Map.of("q", "gletscher"), found -> found.getList("content.id").contains(bookId));
        await().atMost(Duration.ofSeconds(10)).pollInterval(Duration.ofMillis(200))
                .until(this::pendingDeliveries, count -> count == 0);
    }

    @Test
    void aBookImportedDuringAReindexAlsoReachesTheIndexBeingBuilt() throws IOException {
        bookIndex.create(BUILDING_INDEX);

        var bookId = lookUpIsbn(GERMAN_ISBN);

        awaitSearch(Map.of("q", "gletscher"), found -> found.getList("content.id").contains(bookId));
        await().atMost(Duration.ofSeconds(10)).pollInterval(Duration.ofMillis(200))
                .until(() -> indexedTitle(BUILDING_INDEX, bookId) != null);
    }

    @Test
    void aReindexKeepsADocumentUpdatedWhileItRuns() throws IOException {
        bookIndex.create(BUILDING_INDEX);
        var id = UUID.randomUUID();
        try {
            bookIndex.put(document(id, "Updated title"));

            bookIndex.add(BUILDING_INDEX, List.of(document(id, "Stale title")));

            assertThat(indexedTitle(BUILDING_INDEX, id.toString())).isEqualTo("Updated title");
        } finally {
            elasticsearch.delete(request -> request.index(BookIndex.ALIAS).id(id.toString()));
        }
    }

    @Test
    void anUpdateAfterAnUnpublishedIndexIsDiscardedDoesNotRecreateIt() throws IOException {
        bookIndex.create(BUILDING_INDEX);
        bookIndex.discardUnpublished(BUILDING_INDEX);
        var id = UUID.randomUUID();
        try {
            bookIndex.put(document(id, "Some title"));

            assertThat(elasticsearch.indices().exists(request -> request.index(BUILDING_INDEX)).value()).isFalse();
        } finally {
            elasticsearch.delete(request -> request.index(BookIndex.ALIAS).id(id.toString()));
        }
    }

    private static BookDocument document(UUID id, String title) {
        return new BookDocument(id, title, null, List.of(), List.of(), null, List.of(), List.of(), null, 0);
    }

    private String indexedTitle(String index, String id) throws IOException {
        var found = elasticsearch.get(request -> request.index(index).id(id), BookDocument.class);
        return found.found() ? found.source().title() : null;
    }

    private long failedDeliveries() {
        return jdbc.sql("""
                SELECT count(*) FROM event_publication
                WHERE listener_id LIKE '%BookIndexUpdater%' AND status IN ('FAILED', 'RESUBMITTED')
                """).query(Long.class).single();
    }

    private long pendingDeliveries() {
        return jdbc.sql("SELECT count(*) FROM event_publication WHERE listener_id LIKE '%BookIndexUpdater%'")
                .query(Long.class).single();
    }

    private static String lookUpIsbn(String isbn13) {
        return given()
                .auth().oauth2(reader)
                .when().get("/api/v1/books/isbn/{isbn}", isbn13)
                .then().statusCode(200)
                .extract().path("book.id");
    }

    private static JsonPath awaitSearch(Map<String, ?> params, Predicate<JsonPath> condition) {
        return await().atMost(Duration.ofSeconds(30)).pollInterval(Duration.ofMillis(200))
                .until(() -> search(params), condition::test);
    }

    private static JsonPath search(Map<String, ?> params) {
        return given()
                .auth().oauth2(reader)
                .queryParams(params)
                .when().get("/api/v1/books/search")
                .then().statusCode(200)
                .extract().jsonPath();
    }

    private static void serveOpenLibraryRecords() {
        OpenLibraryDumpServer.serveIsbn(GERMAN_ISBN, "/books/OL9998001M");
        OpenLibraryDumpServer.serveIsbn(FRENCH_ISBN, "/books/OL9998002M");
        OpenLibraryDumpServer.serveRecord("/books/OL9998001M.json", "edition-OL9998001M.json");
        OpenLibraryDumpServer.serveRecord("/books/OL9998002M.json", "edition-OL9998002M.json");
        OpenLibraryDumpServer.serveRecord("/works/OL9998001W.json", "work-OL9998001W.json");
        OpenLibraryDumpServer.serveRecord("/authors/OL9998001A.json", "author-OL9998001A.json");
    }
}
