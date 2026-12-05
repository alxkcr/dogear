package com.alexkuchar.dogear.catalog;

import org.junit.jupiter.api.Test;

import static com.alexkuchar.dogear.catalog.OpenLibraryDumpServer.EDITIONS;
import static com.alexkuchar.dogear.catalog.OpenLibraryDumpServer.SERVER;
import static com.alexkuchar.dogear.catalog.OpenLibraryDumpServer.WORKS;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;

class CatalogImportApiTest extends CatalogApiTest {

    private static final int TOP_WORKS = 1000;
    private static final String ATOMIC_HABITS = "/works/OL17930368W";
    private static final String PROMOTED_BY_REDIRECTS = "/works/OL19888731W";
    private static final String JUST_BELOW_THE_CUT = "/works/OL38077499W";
    private static final String WORK_WITH_REDIRECTED_AUTHOR = "/works/OL1968368W";

    private static String adminToken;

    private String admin() {
        if (adminToken == null) {
            adminToken = adminAccessToken();
        }
        return adminToken;
    }

    @Test
    void adminImportsThePopularWorksAndReadersCanOpenThem() {
        var admin = admin();

        var status = importCatalog(admin);

        assertThat(status.getString("status")).isEqualTo("COMPLETED");
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/{id}", bookId(ATOMIC_HABITS))
                .then().statusCode(200)
                .body("title", equalTo("Atomic Habits"))
                .body("authors.name", contains("James Clear"))
                .body("description", startsWith("No matter your goals"))
                .body("firstPublishYear", equalTo(2018));
    }

    @Test
    void jobStatusReportsStateAndCountsOfEveryStep() {
        var status = importCatalog(admin());

        assertThat(status.getString("job")).isEqualTo("catalogImport");
        assertThat(status.getList("steps.name")).containsExactly(
                "loadRedirects", "rankWorks", "importWorks", "importAuthors", "importEditions");
        assertThat(status.getList("steps.status")).containsOnly("COMPLETED");
        assertThat(status.getInt("steps.find { it.name == 'rankWorks' }.writeCount")).isEqualTo(TOP_WORKS);
        assertThat(status.getInt("steps.find { it.name == 'importWorks' }.writeCount")).isEqualTo(TOP_WORKS);
        assertThat(status.getInt("steps.find { it.name == 'importEditions' }.writeCount")).isPositive();
    }

    @Test
    void importsOnlyTheTopWorks() {
        importCatalog(admin());

        assertThat(count("books")).isEqualTo(TOP_WORKS);
        assertThat(bookExists(JUST_BELOW_THE_CUT)).isFalse();
    }

    @Test
    void rerunUpdatesBooksInsteadOfDuplicatingThem() {
        var admin = admin();
        importCatalog(admin);
        var id = bookId(ATOMIC_HABITS);
        var editions = count("editions");
        var authors = count("authors");

        var status = importCatalog(admin);

        assertThat(status.getString("status")).isEqualTo("COMPLETED");
        assertThat(bookId(ATOMIC_HABITS)).isEqualTo(id);
        assertThat(count("books")).isEqualTo(TOP_WORKS);
        assertThat(count("editions")).isEqualTo(editions);
        assertThat(count("authors")).isEqualTo(authors);
    }

    @Test
    void interruptedImportResumesWithoutRepeatingFinishedSteps() {
        var admin = admin();
        OpenLibraryDumpServer.breakDownload(SERVER, EDITIONS);

        var failed = importCatalog(admin);

        assertThat(failed.getString("status")).isEqualTo("FAILED");
        assertThat(failed.getString("steps.find { it.name == 'importEditions' }.status")).isEqualTo("FAILED");
        var worksDownloads = OpenLibraryDumpServer.downloads(SERVER, WORKS);
        OpenLibraryDumpServer.serve(SERVER, EDITIONS);

        var resumed = importCatalog(admin);

        assertThat(resumed.getString("status")).isEqualTo("COMPLETED");
        assertThat(resumed.getList("steps.name")).containsExactly("importEditions");
        assertThat(OpenLibraryDumpServer.downloads(SERVER, WORKS)).isEqualTo(worksDownloads);
    }

    @Test
    void honorsOpenLibraryRedirects() {
        importCatalog(admin());

        assertThat(bookExists(PROMOTED_BY_REDIRECTS)).isTrue();
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/{id}", bookId(WORK_WITH_REDIRECTED_AUTHOR))
                .then().statusCode(200)
                .body("title", equalTo("The 48 Laws of Power"))
                .body("authors.name", contains("Robert Greene"));
    }

    @Test
    void identifiesItselfToOpenLibrary() {
        importCatalog(admin());

        assertThat(OpenLibraryDumpServer.userAgents(SERVER)).containsOnly("dogear/1.0 (dogear@alexkuchar.com)");
    }

    @Test
    void secondStartWhileRunningIsRejected() {
        var admin = admin();
        OpenLibraryDumpServer.delayDownload(SERVER, EDITIONS, 3000);
        var running = startImport(admin);

        given()
                .auth().oauth2(admin)
                .when().post("/api/v1/admin/catalog-import")
                .then().statusCode(409)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/catalog-import-running"));

        assertThat(awaitJob(admin, running).getString("status")).isEqualTo("COMPLETED");
    }

    @Test
    void readersCannotStartTheImport() {
        given()
                .auth().oauth2(userAccessToken())
                .when().post("/api/v1/admin/catalog-import")
                .then().statusCode(403)
                .contentType("application/problem+json");
    }

    @Test
    void readersCannotSeeJobStatus() {
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/admin/jobs/{id}", 1)
                .then().statusCode(403);
    }

    @Test
    void unknownJobIsNotFound() {
        given()
                .auth().oauth2(admin())
                .when().get("/api/v1/admin/jobs/{id}", Long.MAX_VALUE)
                .then().statusCode(404)
                .contentType("application/problem+json");
    }
}
