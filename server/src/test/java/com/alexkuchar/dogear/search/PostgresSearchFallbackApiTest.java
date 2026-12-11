package com.alexkuchar.dogear.search;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.TestcontainersConfiguration;
import com.alexkuchar.dogear.catalog.OpenLibraryDumpServer;
import io.restassured.path.json.JsonPath;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;

import static com.alexkuchar.dogear.catalog.OpenLibraryDumpServer.SEARCH;
import static com.alexkuchar.dogear.catalog.OpenLibraryDumpServer.SERVER;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@Import(OpenLibraryDumpServer.class)
class PostgresSearchFallbackApiTest extends ApiTest {

    private static String reader;

    @BeforeEach
    void importCatalogOnce() {
        if (reader == null) {
            var admin = adminAccessToken();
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
            await().atMost(Duration.ofSeconds(60)).pollInterval(Duration.ofMillis(500))
                    .until(() -> search(Map.of("q", "Dune")).getList("content.title"), titles -> titles.contains("Dune"));
        }
        SERVER.resetRequests();
    }

    @Test
    void whileElasticsearchIsDownSearchAnswersFromPostgresInTheSameShape() {
        var fromElasticsearch = search(Map.of("q", "Dune"));
        var dune = fromElasticsearch.getString("content.find { it.title == 'Dune' }.id");

        var fromPostgres = whileElasticsearchIsDown(() -> search(Map.of("q", "Dune")));

        assertThat(fromPostgres.getString("content[0].id")).isEqualTo(dune);
        assertThat(fromPostgres.<Map<String, Object>>getList("content").getFirst())
                .isEqualTo(fromElasticsearch.<Map<String, Object>>getList("content")
                        .stream().filter(hit -> dune.equals(hit.get("id"))).findFirst().orElseThrow());
        assertThat(fromPostgres.<String>getList("content.source")).containsOnly("dogear");
        assertThat(fromPostgres.getInt("page.totalElements")).isPositive();
    }

    @Test
    void thePostgresFallbackMatchesTitlesAndAuthorsFuzzily() {
        var results = whileElasticsearchIsDown(() -> List.of(
                search(Map.of("q", "harry poter")),
                search(Map.of("q", "Tolkein"))));

        assertThat(results.get(0).<String>getList("content.title")).anyMatch(title -> title.startsWith("Harry Potter"));
        assertThat(results.get(1).<String>getList("content.authors.name.flatten()")).contains("J.R.R. Tolkien");
    }

    @Test
    void thePostgresFallbackKeepsFiltersAndPaging() {
        var results = whileElasticsearchIsDown(() -> List.of(
                search(Map.of("genre", "FANTASY", "size", 5)),
                search(Map.of("genre", "FANTASY", "size", 5, "page", 1)),
                search(Map.of("q", "harry potter", "language", "eng"))));

        var first = results.get(0);
        assertThat(first.<Object>getList("content")).hasSize(5);
        assertThat(first.<List<String>>getList("content.genres")).allMatch(genres -> genres.contains("FANTASY"));
        assertThat(first.getInt("page.totalElements")).isGreaterThan(5);
        assertThat(results.get(1).<String>getList("content.id")).doesNotContainAnyElementsOf(first.getList("content.id"));
        assertThat(results.get(2).<List<String>>getList("content.languages")).allMatch(languages -> languages.contains("eng"));
    }

    @Test
    void whileElasticsearchIsDownPostgresDecidesWhetherOpenLibraryIsAsked() {
        OpenLibraryDumpServer.serveSearch("search-kraniche.json");

        var results = whileElasticsearchIsDown(() -> List.of(
                searchOpenLibrary("harry potter"),
                searchOpenLibrary("kraniche")));

        assertThat(results.get(0).<Object>getList("content")).isEmpty();
        assertThat(results.get(1).<String>getList("content.openLibraryKey")).hasSize(2);
        assertThat(SERVER.countRequestsMatching(getRequestedFor(urlPathEqualTo(SEARCH)).build()).getCount())
                .isEqualTo(1);
    }

    private static <T> T whileElasticsearchIsDown(Supplier<T> requests) {
        TestcontainersConfiguration.pauseElasticsearch();
        try {
            return requests.get();
        } finally {
            TestcontainersConfiguration.unpauseElasticsearch();
        }
    }

    private static JsonPath search(Map<String, ?> params) {
        return given()
                .auth().oauth2(reader)
                .queryParams(params)
                .when().get("/api/v1/books/search")
                .then().statusCode(200)
                .extract().jsonPath();
    }

    private static JsonPath searchOpenLibrary(String text) {
        return given()
                .auth().oauth2(reader)
                .queryParam("q", text)
                .when().get("/api/v1/books/search/open-library")
                .then().statusCode(200)
                .extract().jsonPath();
    }
}
