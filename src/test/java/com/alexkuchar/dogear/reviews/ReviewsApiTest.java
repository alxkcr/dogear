package com.alexkuchar.dogear.reviews;

import com.alexkuchar.dogear.Mailpit;
import com.alexkuchar.dogear.catalog.CatalogApiTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

class ReviewsApiTest extends CatalogApiTest {

    private static final Pattern VERIFICATION_LINK = Pattern.compile("https://dogear\\.test/\\S+");
    private static final String DUNE = "/works/OL893414W";
    private static final String MOBY_DICK = "/works/OL102749W";

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private Mailpit mailpit;

    @BeforeEach
    void importCatalogOnce() {
        if (!catalogImported()) {
            importCatalog(adminAccessToken());
        }
    }

    private boolean catalogImported() {
        return jdbc.sql("""
                SELECT count(*) FROM batch_job_execution e
                JOIN batch_job_instance i ON i.job_instance_id = e.job_instance_id
                WHERE i.job_name = 'catalogImport' AND e.status = 'COMPLETED'
                """).query(Long.class).single() > 0;
    }

    @Test
    void aReaderWhoReadABookCanReviewIt() {
        var reader = verifiedReader();
        var book = bookId(MOBY_DICK);
        shelve(reader, book, "READ");

        post(reader, book, review(4, "Call me Ishmael.", true))
                .then().statusCode(201)
                .body("bookId", equalTo(book.toString()))
                .body("rating", equalTo(4))
                .body("text", equalTo("Call me Ishmael."))
                .body("spoiler", equalTo(true))
                .body("reviewer.displayName", equalTo("Ada"));

        reviewsOf(reader, book, Map.of())
                .then().statusCode(200)
                .body("content.text", contains("Call me Ishmael."))
                .body("content.rating", contains(4))
                .body("page.totalElements", equalTo(1));
    }

    @Test
    void readersWithoutAVerifiedEmailCannotReview() {
        var reader = userAccessToken();
        var dune = bookId(DUNE);
        shelve(reader, dune, "READ");

        post(reader, dune, review(5, null, false))
                .then().statusCode(403)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/email-not-verified"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"READING", "DID_NOT_FINISH"})
    void aReaderWhoStartedABookCanReviewIt(String status) {
        var reader = verifiedReader();
        var dune = bookId(DUNE);
        shelve(reader, dune, status);

        post(reader, dune, review(3, null, false))
                .then().statusCode(201)
                .body("text", nullValue())
                .body("spoiler", equalTo(false));
    }

    @Test
    void booksNotStartedCannotBeReviewed() {
        var reader = verifiedReader();
        var dune = bookId(DUNE);

        post(reader, dune, review(5, "Haven't read it.", false))
                .then().statusCode(409)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/book-not-started"));

        shelve(reader, dune, "WANT_TO_READ");

        post(reader, dune, review(5, "Haven't read it.", false))
                .then().statusCode(409)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/book-not-started"));
    }

    private String verifiedReader() {
        var email = uniqueEmail();
        registerUser(email);
        var matcher = VERIFICATION_LINK.matcher(mailpit.awaitMessageTo(email).text());
        assertThat(matcher.find()).isTrue();
        var link = URI.create(matcher.group());
        given().urlEncodingEnabled(false)
                .when().get(link.getRawPath() + "?" + link.getRawQuery())
                .then().statusCode(200);
        return accessToken(email, PASSWORD);
    }

    private static Map<String, Object> review(int rating, String text, boolean spoiler) {
        var review = new HashMap<String, Object>();
        review.put("rating", rating);
        review.put("text", text);
        review.put("spoiler", spoiler);
        return review;
    }

    private static void shelve(String token, UUID bookId, String status) {
        given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(Map.of("bookId", bookId, "status", status))
                .when().post("/api/v1/me/shelf")
                .then().statusCode(201);
    }

    private static Response post(String token, UUID bookId, Map<String, Object> review) {
        return given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(review)
                .when().post("/api/v1/books/{bookId}/reviews", bookId);
    }

    private static Response reviewsOf(String token, UUID bookId, Map<String, ?> query) {
        return given()
                .auth().oauth2(token)
                .queryParams(query)
                .when().get("/api/v1/books/{bookId}/reviews", bookId);
    }
}
