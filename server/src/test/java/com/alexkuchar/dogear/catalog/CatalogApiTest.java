package com.alexkuchar.dogear.catalog;

import com.alexkuchar.dogear.ApiTest;
import io.restassured.path.json.JsonPath;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import static io.restassured.RestAssured.given;
import static org.awaitility.Awaitility.await;

@Import({OpenLibraryDumpServer.class, PublishedBookEvents.class})
public abstract class CatalogApiTest extends ApiTest {

    @Autowired
    private JdbcClient jdbc;

    @AfterEach
    void restoreDumps() {
        OpenLibraryDumpServer.serveAllDumps(OpenLibraryDumpServer.SERVER);
    }

    protected long startImport(String adminToken) {
        return given()
                .auth().oauth2(adminToken)
                .when().post("/api/v1/admin/catalog-import")
                .then().statusCode(202)
                .extract().jsonPath().getLong("id");
    }

    protected JsonPath awaitJob(String adminToken, long executionId) {
        return await().atMost(Duration.ofSeconds(90)).pollInterval(Duration.ofMillis(200))
                .until(() -> jobStatus(adminToken, executionId),
                        status -> !status.getString("status").matches("STARTING|STARTED|STOPPING"));
    }

    protected JsonPath jobStatus(String adminToken, long executionId) {
        return given()
                .auth().oauth2(adminToken)
                .when().get("/api/v1/admin/jobs/{id}", executionId)
                .then().statusCode(200)
                .extract().jsonPath();
    }

    protected JsonPath importCatalog(String adminToken) {
        return awaitJob(adminToken, startImport(adminToken));
    }

    protected UUID bookId(String openLibraryKey) {
        return jdbc.sql("SELECT id FROM books WHERE open_library_key = ?")
                .param(openLibraryKey)
                .query(UUID.class)
                .single();
    }

    protected boolean bookExists(String openLibraryKey) {
        return jdbc.sql("SELECT count(*) FROM books WHERE open_library_key = ?")
                .param(openLibraryKey)
                .query(Long.class)
                .single() > 0;
    }

    protected long count(String table) {
        return jdbc.sql("SELECT count(*) FROM " + table).query(Long.class).single();
    }
}
