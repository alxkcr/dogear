package com.alexkuchar.dogear.catalog;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.TestcontainersConfiguration;
import io.restassured.response.Response;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import static io.restassured.RestAssured.given;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.is;

@Import(OpenLibraryDumpServer.class)
class BookCacheApiTest extends ApiTest {

    private static final String RENAMED = "Renamed behind the cache";

    private static String reader;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    private BookCacheEviction eviction;

    private UUID bookId;
    private String openLibraryKey;
    private String originalTitle;
    private String isbn;
    private String originalPublisher;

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
        }
        var edition = jdbc.sql("""
                SELECT i.isbn_13, e.book_id, b.open_library_key, b.title, e.publisher
                FROM edition_isbns i
                JOIN editions e ON e.id = i.edition_id
                JOIN books b ON b.id = e.book_id
                WHERE e.publisher IS NOT NULL
                ORDER BY i.isbn_13
                LIMIT 1
                """).query((rs, row) -> new String[] {
                rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5)}).single();
        isbn = edition[0];
        bookId = UUID.fromString(edition[1]);
        openLibraryKey = edition[2];
        originalTitle = edition[3];
        originalPublisher = edition[4];
    }

    @AfterEach
    void restoreBook() {
        TestcontainersConfiguration.unpauseRedisIfPaused();
        jdbc.sql("UPDATE books SET title = :title WHERE id = :id")
                .param("title", originalTitle).param("id", bookId).update();
        jdbc.sql("UPDATE editions SET publisher = :publisher WHERE id = (SELECT edition_id FROM edition_isbns WHERE isbn_13 = :isbn)")
                .param("publisher", originalPublisher).param("isbn", isbn).update();
        transaction.executeWithoutResult(status -> events.publishEvent(new BookUpdated(bookId, openLibraryKey)));
    }

    @Test
    void aBookIsReadFromTheCacheOnceItWasRequested() {
        getBook().then().body("title", is(originalTitle));

        renameBehindTheCache();

        getBook().then().body("title", is(originalTitle));
    }

    @Test
    void anIsbnLookupIsReadFromTheCacheOnceItWasRequested() {
        getIsbn().then().body("edition.publisher", is(originalPublisher)).body("book.id", is(bookId.toString()));

        jdbc.sql("UPDATE editions SET publisher = 'Changed' WHERE id = (SELECT edition_id FROM edition_isbns WHERE isbn_13 = :isbn)")
                .param("isbn", isbn).update();

        getIsbn().then().body("edition.publisher", is(originalPublisher));
    }

    @Test
    void anUpdatedBookIsEvictedFromTheCache() {
        getBook();
        renameBehindTheCache();

        transaction.executeWithoutResult(status -> events.publishEvent(new BookUpdated(bookId, openLibraryKey)));

        getBook().then().body("title", is(RENAMED));
    }

    @Test
    void anUpdatedBookEvictsItsIsbnLookups() {
        getIsbn();
        jdbc.sql("UPDATE editions SET publisher = 'Changed' WHERE id = (SELECT edition_id FROM edition_isbns WHERE isbn_13 = :isbn)")
                .param("isbn", isbn).update();

        transaction.executeWithoutResult(status -> events.publishEvent(new BookUpdated(bookId, openLibraryKey)));

        getIsbn().then().body("edition.publisher", is("Changed"));
    }

    @Test
    void aCatalogImportClearsTheCache() {
        getBook();
        getIsbn();
        renameBehindTheCache();
        jdbc.sql("UPDATE editions SET publisher = 'Changed' WHERE id = (SELECT edition_id FROM edition_isbns WHERE isbn_13 = :isbn)")
                .param("isbn", isbn).update();

        eviction.on(new CatalogImported(0));

        getBook().then().body("title", is(RENAMED));
        getIsbn().then().body("edition.publisher", is("Changed")).body("book.title", is(RENAMED));
    }

    @Test
    void whileRedisIsDownBooksAreReadFromPostgres() {
        getBook();
        renameBehindTheCache();

        TestcontainersConfiguration.pauseRedis();

        getBook().then().body("title", is(RENAMED));
        getIsbn().then().body("book.title", is(RENAMED));
        given().when().get("/actuator/health/readiness").then().statusCode(200).body("status", is("UP"));
    }

    private void renameBehindTheCache() {
        jdbc.sql("UPDATE books SET title = :title WHERE id = :id").param("title", RENAMED).param("id", bookId).update();
    }

    private Response getBook() {
        return given()
                .auth().oauth2(reader)
                .when().get("/api/v1/books/{id}", bookId)
                .then().statusCode(200)
                .extract().response();
    }

    private Response getIsbn() {
        return given()
                .auth().oauth2(reader)
                .when().get("/api/v1/books/isbn/{isbn}", isbn)
                .then().statusCode(200)
                .extract().response();
    }
}
