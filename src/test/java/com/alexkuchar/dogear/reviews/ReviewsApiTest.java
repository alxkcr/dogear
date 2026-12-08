package com.alexkuchar.dogear.reviews;

import com.alexkuchar.dogear.Mailpit;
import com.alexkuchar.dogear.MutableClock;
import com.alexkuchar.dogear.catalog.CatalogApiTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.net.URI;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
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
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;

class ReviewsApiTest extends CatalogApiTest {

    private static final Pattern VERIFICATION_LINK = Pattern.compile("https://dogear\\.test/\\S+");
    private static final String DUNE = "/works/OL893414W";
    private static final String MOBY_DICK = "/works/OL102749W";
    private static final String FAHRENHEIT_451 = "/works/OL103123W";
    private static final String CANDIDE = "/works/OL100672W";
    private static final String JANE_EYRE = "/works/OL1095427W";
    private static final String HOLES = "/works/OL116250W";
    private static final String ANIMAL_FARM = "/works/OL1168007W";
    private static final String THE_SHINING = "/works/OL81633W";

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private Mailpit mailpit;

    @Autowired
    private MutableClock clock;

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

    @Test
    void aReaderCanReviewABookOnlyOnce() {
        var reader = verifiedReader();
        var book = bookId(FAHRENHEIT_451);
        shelve(reader, book, "READ");
        post(reader, book, review(4, "First take.", false)).then().statusCode(201);

        post(reader, book, review(2, "Second take.", false))
                .then().statusCode(409)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/review-already-exists"));

        reviewsOf(reader, book, Map.of())
                .then().statusCode(200)
                .body("content.text", contains("First take."));
    }

    @Test
    void aReaderCanUpdateTheirReview() {
        var reader = verifiedReader();
        var book = bookId(CANDIDE);
        shelve(reader, book, "READING");
        var createdAt = post(reader, book, review(2, "Too cheerful.", false))
                .then().statusCode(201)
                .extract().path("createdAt");
        clock.advance(Duration.ofMinutes(5));

        update(reader, book, review(5, "Il faut cultiver notre jardin.", true))
                .then().statusCode(200)
                .body("rating", equalTo(5))
                .body("text", equalTo("Il faut cultiver notre jardin."))
                .body("spoiler", equalTo(true))
                .body("createdAt", equalTo(createdAt))
                .body("updatedAt", not(equalTo(createdAt)));

        own(reader, book)
                .then().statusCode(200)
                .body("rating", equalTo(5))
                .body("text", equalTo("Il faut cultiver notre jardin."));
        reviewsOf(reader, book, Map.of())
                .then().statusCode(200)
                .body("content.rating", contains(5));
    }

    @Test
    void aReaderCanDeleteTheirReviewAndWriteANewOne() {
        var reader = verifiedReader();
        var book = bookId(JANE_EYRE);
        shelve(reader, book, "READ");
        post(reader, book, review(3, "Reader, I reviewed it.", false)).then().statusCode(201);

        delete(reader, book).then().statusCode(204);

        own(reader, book).then().statusCode(404);
        reviewsOf(reader, book, Map.of()).then().statusCode(200).body("content", empty());
        post(reader, book, review(4, "On second thought.", false)).then().statusCode(201);
    }

    @Test
    void readersCannotTouchAReviewTheyHaveNotWritten() {
        var author = verifiedReader();
        var other = verifiedReader();
        var book = bookId(DUNE);
        shelve(author, book, "READ");
        post(author, book, review(5, "Mine.", false)).then().statusCode(201);

        for (var response : List.of(own(other, book), update(other, book, review(1, "Hijacked.", false)),
                delete(other, book))) {
            response.then().statusCode(404)
                    .contentType("application/problem+json")
                    .body("type", equalTo("https://dogear.alexkuchar.com/problems/review-not-found"));
        }
        own(author, book).then().statusCode(200).body("text", equalTo("Mine."));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 6})
    void ratingsOutsideOneToFiveAreRejected(int rating) {
        var reader = verifiedReader();
        var book = bookId(DUNE);
        shelve(reader, book, "READ");

        post(reader, book, review(rating, null, false))
                .then().statusCode(400)
                .contentType("application/problem+json");
    }

    @Test
    void aBooksReviewsAreListedNewestFirstAndPaged() {
        var book = bookId(HOLES);
        var first = verifiedReader();
        var second = verifiedReader();
        var third = verifiedReader();
        for (var reader : List.of(first, second, third)) {
            shelve(reader, book, "READ");
        }
        post(first, book, review(3, "Oldest.", false)).then().statusCode(201);
        clock.advance(Duration.ofMinutes(1));
        post(second, book, review(4, "Middle.", false)).then().statusCode(201);
        clock.advance(Duration.ofMinutes(1));
        post(third, book, review(5, "Newest.", false)).then().statusCode(201);
        clock.advance(Duration.ofMinutes(1));
        update(first, book, review(2, "Oldest, edited.", false)).then().statusCode(200);

        reviewsOf(first, book, Map.of("size", 2))
                .then().statusCode(200)
                .body("content.text", contains("Newest.", "Middle."))
                .body("page.totalElements", equalTo(3))
                .body("page.totalPages", equalTo(2));
        reviewsOf(first, book, Map.of("size", 2, "page", 1))
                .then().statusCode(200)
                .body("content.text", contains("Oldest, edited."));
    }

    @Test
    void hiddenReviewsAreNotListed() {
        var book = bookId(HOLES);
        var reader = verifiedReader();
        shelve(reader, book, "READ");
        var id = post(reader, book, review(1, "Hide me.", false))
                .then().statusCode(201)
                .extract().path("id");

        jdbc.sql("UPDATE reviews SET hidden = true WHERE id = ?::uuid").param(id).update();

        reviewsOf(reader, book, Map.of())
                .then().statusCode(200)
                .body("content.text", not(hasItem("Hide me.")));
    }

    @Test
    void reviewsOfAnUnknownBookAreNotFound() {
        reviewsOf(userAccessToken(), UUID.randomUUID(), Map.of())
                .then().statusCode(404)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/book-not-found"));
    }

    @Test
    void reviewsRequireAuthentication() {
        given().when().get("/api/v1/books/{bookId}/reviews", bookId(DUNE)).then().statusCode(401);
        given().contentType(ContentType.JSON).body(review(5, null, false))
                .when().post("/api/v1/books/{bookId}/reviews", bookId(DUNE))
                .then().statusCode(401);
    }

    @Test
    void reviewsUpdateTheBooksAverageRatingAndReviewCount() {
        var book = bookId(ANIMAL_FARM);
        var first = verifiedReader();
        var second = verifiedReader();
        shelve(first, book, "READ");
        shelve(second, book, "READ");
        book(first, book).then().statusCode(200)
                .body("averageRating", nullValue())
                .body("reviewCount", equalTo(0));

        post(first, book, review(4, null, false)).then().statusCode(201);
        post(second, book, review(5, null, false)).then().statusCode(201);
        awaitBook(first, book, 4.5f, 2);
        awaitSearchResult(first, book, 4.5f, 2);

        update(second, book, review(1, null, false)).then().statusCode(200);
        awaitBook(first, book, 2.5f, 2);
        awaitSearchResult(first, book, 2.5f, 2);

        delete(first, book).then().statusCode(204);
        awaitBook(first, book, 1.0f, 1);
        awaitSearchResult(first, book, 1.0f, 1);
    }

    @Test
    void hiddenReviewsDoNotCountTowardTheAverageRating() {
        var book = bookId(THE_SHINING);
        var hidden = verifiedReader();
        var visible = verifiedReader();
        shelve(hidden, book, "READ");
        shelve(visible, book, "READ");
        var id = post(hidden, book, review(1, null, false))
                .then().statusCode(201)
                .extract().path("id");
        jdbc.sql("UPDATE reviews SET hidden = true WHERE id = ?::uuid").param(id).update();

        post(visible, book, review(5, null, false)).then().statusCode(201);

        awaitBook(visible, book, 5.0f, 1);
    }

    private static void awaitBook(String token, UUID bookId, float averageRating, int reviewCount) {
        await().atMost(Duration.ofSeconds(10)).pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> book(token, bookId).then().statusCode(200)
                        .body("averageRating", equalTo(averageRating))
                        .body("reviewCount", equalTo(reviewCount)));
    }

    private static void awaitSearchResult(String token, UUID bookId, float averageRating, int reviewCount) {
        var result = "content.find { it.id == '" + bookId + "' }";
        await().atMost(Duration.ofSeconds(60)).pollInterval(Duration.ofMillis(200))
                .untilAsserted(() -> given()
                        .auth().oauth2(token)
                        .queryParam("q", "Animal Farm")
                        .when().get("/api/v1/books/search")
                        .then().statusCode(200)
                        .body(result + ".averageRating", equalTo(averageRating))
                        .body(result + ".reviewCount", equalTo(reviewCount)));
    }

    private static Response book(String token, UUID bookId) {
        return given()
                .auth().oauth2(token)
                .when().get("/api/v1/books/{id}", bookId);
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
                .body(Map.of("bookId", bookId, "status", status, "totalPages", 300))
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

    private static Response own(String token, UUID bookId) {
        return given()
                .auth().oauth2(token)
                .when().get("/api/v1/me/reviews/{bookId}", bookId);
    }

    private static Response update(String token, UUID bookId, Map<String, Object> review) {
        return given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(review)
                .when().put("/api/v1/me/reviews/{bookId}", bookId);
    }

    private static Response delete(String token, UUID bookId) {
        return given()
                .auth().oauth2(token)
                .when().delete("/api/v1/me/reviews/{bookId}", bookId);
    }

    private static Response reviewsOf(String token, UUID bookId, Map<String, ?> query) {
        return given()
                .auth().oauth2(token)
                .queryParams(query)
                .when().get("/api/v1/books/{bookId}/reviews", bookId);
    }
}
