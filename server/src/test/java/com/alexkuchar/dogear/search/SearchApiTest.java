package com.alexkuchar.dogear.search;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.catalog.OpenLibraryDumpServer;
import io.restassured.path.json.JsonPath;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.startsWith;

@Import(OpenLibraryDumpServer.class)
class SearchApiTest extends ApiTest {

    private static String admin;
    private static String reader;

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
            assertThat(awaitJob(importId).getString("status")).isEqualTo("COMPLETED");
        }
    }

    @Test
    void completedImportMakesTheCatalogSearchable() {
        var titles = await().atMost(Duration.ofSeconds(60)).pollInterval(Duration.ofMillis(500))
                .until(() -> titles(search(Map.of("q", "Dune"))), found -> !found.isEmpty());

        assertThat(titles).contains("Dune");
    }

    @Test
    void toleratesTypos() {
        assertThat(titles(searchIndexed(Map.of("q", "Atomic Habbits")))).first().isEqualTo("Atomic Habits");
    }

    @Test
    void resultsCarryTheBookAndItsAuthors() {
        Map<String, Object> first = searchIndexed(Map.of("q", "Dune")).getMap("content[0]");
        assertThat(first).containsOnlyKeys(
                "id", "openLibraryKey", "title", "authors", "firstPublishYear", "genres", "languages", "averageRating",
                "reviewCount", "cover", "source");
        assertThat(first.get("title")).isEqualTo("Dune");
        assertThat(first.get("source")).isEqualTo("dogear");
    }

    @Test
    void foldsUmlauts() {
        assertThat(titles(searchIndexed(Map.of("q", "Godel Escher Bach")))).first().isEqualTo("Gödel, Escher, Bach");
    }

    @Test
    void matchesWordPrefixesAsYouType() {
        assertThat(titles(searchIndexed(Map.of("q", "hunger gam")))).first().isEqualTo("The Hunger Games");
    }

    @Test
    void matchesAuthorsThatSoundAlike() {
        assertThat(titles(searchIndexed(Map.of("q", "Tolkein")))).contains("The Hobbit");
        assertThat(titles(searchIndexed(Map.of("q", "Kwelo", "size", 100)))).contains("O Alquimista");
    }

    @Test
    void filtersByGenre() {
        var unfiltered = searchIndexed(Map.of("q", "harry potter", "size", 100));
        var result = search(Map.of("q", "harry potter", "genre", "FANTASY", "size", 100));

        assertThat(titles(unfiltered)).contains("Harry Potter and the Goblet of Fire");
        assertThat(titles(result))
                .contains("Harry Potter and the Philosopher's Stone")
                .doesNotContain("Harry Potter and the Goblet of Fire");
        assertThat(result.<List<String>>getList("content.genres")).allSatisfy(
                genres -> assertThat(genres).contains("FANTASY"));
    }

    @Test
    void filtersByEditionLanguage() {
        var result = searchIndexed(Map.of("language", "ger", "size", 100));

        assertThat(result.getInt("page.totalElements")).isPositive();
        assertThat(result.<List<String>>getList("content.languages")).allSatisfy(
                languages -> assertThat(languages).contains("ger"));
    }

    @Test
    void pagesThroughResults() {
        var first = searchIndexed(Map.of("q", "harry potter", "size", 3));
        var second = searchIndexed(Map.of("q", "harry potter", "size", 3, "page", 1));

        assertThat(first.getInt("page.totalElements")).isGreaterThan(3);
        assertThat(first.getInt("page.size")).isEqualTo(3);
        assertThat(titles(first)).hasSize(3).doesNotContainAnyElementsOf(titles(second));
    }

    @Test
    void unknownGenreIsRejected() {
        given()
                .auth().oauth2(reader)
                .queryParam("genre", "CYBERPUNK_OPERA")
                .when().get("/api/v1/books/search")
                .then().statusCode(400)
                .contentType("application/problem+json");
    }

    @Test
    void adminReindexBuildsANewIndexAndReportsItsStatus() {
        searchIndexed(Map.of("q", "Dune"));
        var id = await().atMost(Duration.ofSeconds(60)).pollInterval(Duration.ofMillis(500))
                .until(() -> given()
                        .auth().oauth2(admin)
                        .when().post("/api/v1/admin/search-reindex")
                        .then().extract().response(), response -> response.statusCode() == 202)
                .then().header("Location", startsWith("/api/v1/admin/jobs/"))
                .extract().jsonPath().getLong("id");

        var status = awaitJob(id);

        assertThat(status.getString("job")).isEqualTo("searchReindex");
        assertThat(status.getString("status")).isEqualTo("COMPLETED");
        assertThat(status.getList("steps.name")).containsExactly("createIndex", "indexBooks", "swapAlias");
        assertThat(status.getInt("steps.find { it.name == 'indexBooks' }.writeCount")).isEqualTo(1000);
        assertThat(titles(search(Map.of("q", "Dune")))).contains("Dune");
    }

    @Test
    void readersCannotReindex() {
        given()
                .auth().oauth2(reader)
                .when().post("/api/v1/admin/search-reindex")
                .then().statusCode(403);
    }

    private static JsonPath searchIndexed(Map<String, ?> params) {
        await().atMost(Duration.ofSeconds(60)).pollInterval(Duration.ofMillis(500))
                .until(() -> search(Map.of("q", "Dune")).getInt("page.totalElements"), total -> total > 0);
        return search(params);
    }

    private static JsonPath search(Map<String, ?> params) {
        return given()
                .auth().oauth2(reader)
                .queryParams(params)
                .when().get("/api/v1/books/search")
                .then().statusCode(200)
                .extract().jsonPath();
    }

    private static List<String> titles(JsonPath result) {
        return result.getList("content.title");
    }

    private static JsonPath awaitJob(long executionId) {
        return await().atMost(Duration.ofSeconds(90)).pollInterval(Duration.ofMillis(200))
                .until(() -> jobStatus(executionId),
                        status -> !status.getString("status").matches("STARTING|STARTED|STOPPING"));
    }

    private static JsonPath jobStatus(long executionId) {
        return given()
                .auth().oauth2(admin)
                .when().get("/api/v1/admin/jobs/{id}", executionId)
                .then().statusCode(200)
                .extract().jsonPath();
    }
}
