package com.alexkuchar.dogear.covers;

import com.alexkuchar.dogear.TestcontainersConfiguration;
import com.alexkuchar.dogear.catalog.CatalogApiTest;
import io.restassured.path.json.JsonPath;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

class CoversApiTest extends CatalogApiTest {

    private static final String BUCKET = TestcontainersConfiguration.COVERS_BUCKET;

    private static String admin;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private S3Client s3;

    @Value("${dogear.covers.public-base-url}")
    private String publicBaseUrl;

    @BeforeEach
    void importCatalogOnceAndForgetCovers() {
        if (admin == null) {
            admin = adminAccessToken();
            importCatalog(admin);
        }
        forgetCovers();
    }

    @AfterEach
    void resetCoversApi() {
        CoversApiServer.reset(CoversApiServer.SERVER);
    }

    @Test
    void theCoverJobStoresMediumAndLargeCoversAndBooksLinkToThem() {
        var candidates = candidates(2);
        candidates.forEach(candidate -> CoversApiServer.serveCover(candidate.coverId()));

        var status = runCoverJob(2);

        assertThat(status.getString("status")).isEqualTo("COMPLETED");
        assertThat(status.getInt("steps[0].writeCount")).isEqualTo(2);
        for (var candidate : candidates) {
            var mediumUrl = publicBaseUrl + "/" + candidate.coverId() + "-M.jpg";
            var largeUrl = publicBaseUrl + "/" + candidate.coverId() + "-L.jpg";
            given()
                    .auth().oauth2(userAccessToken())
                    .when().get("/api/v1/books/{id}", candidate.bookId())
                    .then().statusCode(200)
                    .body("cover.medium", equalTo(mediumUrl))
                    .body("cover.large", equalTo(largeUrl));
            assertThat(download(mediumUrl)).isEqualTo(CoversApiServer.image(candidate.coverId(), "M"));
            assertThat(download(largeUrl)).isEqualTo(CoversApiServer.image(candidate.coverId(), "L"));
        }
        assertThat(CoversApiServer.userAgents()).containsExactly("dogear/1.0 (dogear@usedogear.com)");
    }

    @Test
    void searchResultsLinkToStoredCovers() {
        var candidate = candidates(1).getFirst();
        CoversApiServer.serveCover(candidate.coverId());
        runCoverJob(1);
        var title = given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/{id}", candidate.bookId())
                .then().statusCode(200)
                .extract().jsonPath().getString("title");

        var medium = await().atMost(Duration.ofSeconds(60)).pollInterval(Duration.ofMillis(500)).until(
                () -> given()
                        .queryParam("q", title)
                        .queryParam("size", 100)
                        .when().get("/api/v1/books/search")
                        .then().statusCode(200)
                        .extract().jsonPath()
                        .getString("content.find { it.id == '%s' }.cover.medium".formatted(candidate.bookId())),
                Objects::nonNull);

        assertThat(medium).isEqualTo(publicBaseUrl + "/" + candidate.coverId() + "-M.jpg");
    }

    @Test
    void booksWithoutAStoredCoverHaveNoCoverUrl() {
        var candidate = candidates(1).getFirst();

        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/{id}", candidate.bookId())
                .then().statusCode(200)
                .body("cover", nullValue());
    }

    @Test
    void theCoverJobAsksTheCoversApiAtMostOncePerSecond() {
        var candidates = candidates(3);
        candidates.forEach(candidate -> CoversApiServer.serveCover(candidate.coverId()));

        runCoverJob(3);

        var times = CoversApiServer.requestTimes(coverIds(candidates));
        assertThat(times).hasSize(6);
        for (var i = 1; i < times.size(); i++) {
            assertThat(Duration.between(times.get(i - 1), times.get(i))).isGreaterThanOrEqualTo(Duration.ofMillis(980));
        }
    }

    @Test
    void theCoverJobSkipsCoversThatAreAlreadyStoredOrKnownToBeMissing() {
        var candidates = candidates(3);
        var alreadyInBucket = candidates.get(0);
        var notOnOpenLibrary = candidates.get(1);
        var fetched = candidates.get(2);
        storeObject(alreadyInBucket.coverId() + "-M.jpg");
        storeObject(alreadyInBucket.coverId() + "-L.jpg");
        CoversApiServer.serveCover(fetched.coverId());

        var status = runCoverJob(3);

        assertThat(status.getInt("steps[0].readCount")).isEqualTo(3);
        assertThat(status.getInt("steps[0].writeCount")).isEqualTo(2);
        assertThat(status.getInt("steps[0].filterCount")).isEqualTo(1);
        assertThat(CoversApiServer.requestedPaths(coverIds(candidates))).containsExactly(
                CoversApiServer.path(notOnOpenLibrary.coverId(), "M"),
                CoversApiServer.path(fetched.coverId(), "M"),
                CoversApiServer.path(fetched.coverId(), "L"));
        assertThat(coverOf(alreadyInBucket).getString("medium"))
                .isEqualTo(publicBaseUrl + "/" + alreadyInBucket.coverId() + "-M.jpg");
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/{id}", notOnOpenLibrary.bookId())
                .then().statusCode(200)
                .body("cover", nullValue());
        assertThat(coverOf(fetched).getString("large"))
                .isEqualTo(publicBaseUrl + "/" + fetched.coverId() + "-L.jpg");

        CoversApiServer.SERVER.resetRequests();
        runCoverJob(1);

        assertThat(CoversApiServer.requestedPaths()).doesNotContain(
                CoversApiServer.path(alreadyInBucket.coverId(), "M"),
                CoversApiServer.path(notOnOpenLibrary.coverId(), "M"),
                CoversApiServer.path(fetched.coverId(), "M"));
    }

    @Test
    void aFailedFetchIsReportedAndTriedAgainOnTheNextRun() {
        var candidate = candidates(1).getFirst();
        CoversApiServer.SERVER.stubFor(get(urlPathEqualTo(CoversApiServer.path(candidate.coverId(), "M")))
                .willReturn(aResponse().withStatus(503)));

        var failed = runCoverJob(1);

        assertThat(failed.getString("status")).isEqualTo("COMPLETED");
        assertThat(failed.getInt("steps[0].skipCount")).isEqualTo(1);
        assertThat(failed.getInt("steps[0].writeCount")).isZero();

        CoversApiServer.serveCover(candidate.coverId());
        var retried = runCoverJob(1);

        assertThat(retried.getInt("steps[0].writeCount")).isEqualTo(1);
        assertThat(coverOf(candidate).getString("medium"))
                .isEqualTo(publicBaseUrl + "/" + candidate.coverId() + "-M.jpg");
    }

    @Test
    void anAdminCanRemoveACoverAndItIsNotFetchedAgain() {
        var candidate = candidates(1).getFirst();
        CoversApiServer.serveCover(candidate.coverId());
        runCoverJob(1);
        var mediumUrl = publicBaseUrl + "/" + candidate.coverId() + "-M.jpg";
        download(mediumUrl);

        given()
                .auth().oauth2(admin)
                .when().delete("/api/v1/admin/books/{id}/cover", candidate.bookId())
                .then().statusCode(204);

        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/{id}", candidate.bookId())
                .then().statusCode(200)
                .body("cover", nullValue());
        given().when().get(mediumUrl).then().statusCode(404);
        given().when().get(publicBaseUrl + "/" + candidate.coverId() + "-L.jpg").then().statusCode(404);

        CoversApiServer.SERVER.resetRequests();
        runCoverJob(1);

        assertThat(CoversApiServer.requestedPaths()).doesNotContain(CoversApiServer.path(candidate.coverId(), "M"));
    }

    @Test
    void removingACoverIsForAdminsOnlyAndNeedsAKnownBook() {
        var candidate = candidates(1).getFirst();

        given()
                .auth().oauth2(userAccessToken())
                .when().delete("/api/v1/admin/books/{id}/cover", candidate.bookId())
                .then().statusCode(403);
        given()
                .auth().oauth2(admin)
                .when().delete("/api/v1/admin/books/{id}/cover", UUID.randomUUID())
                .then().statusCode(404);
    }

    private JsonPath coverOf(Candidate candidate) {
        return given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/{id}", candidate.bookId())
                .then().statusCode(200)
                .extract().jsonPath().setRootPath("cover");
    }

    private JsonPath runCoverJob(int limit) {
        long executionId = given()
                .auth().oauth2(admin)
                .queryParam("limit", limit)
                .when().post("/api/v1/admin/cover-fetch")
                .then().statusCode(202)
                .extract().jsonPath().getLong("id");
        return awaitJob(admin, executionId);
    }

    private byte[] download(String url) {
        return given().when().get(url).then().statusCode(200).extract().asByteArray();
    }

    private List<Candidate> candidates(int count) {
        return jdbc.sql("""
                        SELECT id, cover_ids[1] AS cover_id FROM books
                        WHERE cardinality(cover_ids) > 0
                        ORDER BY id
                        LIMIT :count
                        """)
                .param("count", count)
                .query((rs, row) -> new Candidate(rs.getObject("id", UUID.class), rs.getLong("cover_id")))
                .list();
    }

    private void forgetCovers() {
        jdbc.sql("DELETE FROM covers").update();
        s3.listObjectsV2Paginator(request -> request.bucket(BUCKET)).contents()
                .forEach(object -> s3.deleteObject(request -> request.bucket(BUCKET).key(object.key())));
    }

    private void storeObject(String key) {
        s3.putObject(request -> request.bucket(BUCKET).key(key), RequestBody.fromString("existing"));
    }

    private static List<Long> coverIds(List<Candidate> candidates) {
        return candidates.stream().map(Candidate::coverId).toList();
    }

    private record Candidate(UUID bookId, long coverId) {
    }
}
