package com.alexkuchar.dogear.search;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.catalog.OpenLibraryDumpServer;
import io.restassured.path.json.JsonPath;
import java.time.Duration;
import java.util.Map;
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

    private static String admin;
    private static String reader;

    @Autowired
    private JdbcClient jdbc;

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
    void forgetFetchedBook() {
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
        OpenLibraryDumpServer.serveRecord("/books/OL9998001M.json", "edition-OL9998001M.json");
        OpenLibraryDumpServer.serveRecord("/works/OL9998001W.json", "work-OL9998001W.json");
        OpenLibraryDumpServer.serveRecord("/authors/OL9998001A.json", "author-OL9998001A.json");
    }
}
