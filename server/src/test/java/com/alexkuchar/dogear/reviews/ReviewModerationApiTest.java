package com.alexkuchar.dogear.reviews;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;

class ReviewModerationApiTest extends ReviewApiTest {

    private static final String TYPE_BASE = "https://dogear.alexkuchar.com/problems/";
    private static final String REPORTED_ONCE = "/works/OL100903W";
    private static final String OWN_REPORT = "/works/OL1026256W";
    private static final String AUTO_HIDDEN = "/works/OL10263W";
    private static final String QUEUED = "/works/OL103134W";
    private static final String REMOVED = "/works/OL1037811W";
    private static final String RESTORED = "/works/OL103858W";

    @Test
    void aReaderCanReportAReviewOnlyOnce() {
        var review = reviewOf(REPORTED_ONCE, 2);
        var reporter = verifiedReader();

        report(reporter, review, "Abusive language.").then().statusCode(204);

        report(reporter, review, "Still abusive.")
                .then().statusCode(409)
                .contentType("application/problem+json")
                .body("type", equalTo(TYPE_BASE + "review-already-reported"));
        queueEntry(review).then().body(entry(review) + ".reportCount", equalTo(1));
    }

    @Test
    void aReportNeedsAReason() {
        var review = reviewOf(REPORTED_ONCE, 3);
        var reporter = verifiedReader();

        report(reporter, review, " ").then().statusCode(400);
        report(reporter, review, "x".repeat(1_001)).then().statusCode(400);
        report(reporter, review, null).then().statusCode(400);
    }

    @Test
    void readersCannotReportTheirOwnReview() {
        var author = verifiedReader();
        var book = bookId(OWN_REPORT);
        shelve(author, book, "READ");
        var review = reviewId(post(author, book, review(5, "My own.", false)));

        report(author, review, "Testing.")
                .then().statusCode(409)
                .contentType("application/problem+json")
                .body("type", equalTo(TYPE_BASE + "own-review"));
    }

    @Test
    void reportingNeedsAVerifiedEmailAndAKnownReview() {
        var review = reviewOf(OWN_REPORT, 2);

        report(userAccessToken(), review, "Spam.")
                .then().statusCode(403)
                .body("type", equalTo(TYPE_BASE + "email-not-verified"));
        report(verifiedReader(), UUID.randomUUID(), "Spam.")
                .then().statusCode(404)
                .body("type", equalTo(TYPE_BASE + "review-not-found"));
    }

    @Test
    void theThirdDistinctReportHidesTheReviewAndUpdatesTheAverageRating() {
        var book = bookId(AUTO_HIDDEN);
        var abusive = reviewOf(book, 1, "Abuse.");
        reviewOf(book, 5, "Lovely.");
        awaitBook(admin(), book, 3.0f, 2);

        report(verifiedReader(), abusive, "Abusive.").then().statusCode(204);
        report(verifiedReader(), abusive, "Abusive.").then().statusCode(204);
        reviewsOf(admin(), book, Map.of()).then().body("content.text", hasItem("Abuse."));

        report(verifiedReader(), abusive, "Abusive.").then().statusCode(204);

        reviewsOf(admin(), book, Map.of()).then().body("content.text", contains("Lovely."));
        awaitBook(admin(), book, 5.0f, 1);
    }

    @Test
    void adminsSeeReportedAndHiddenReviewsInTheQueue() {
        var book = bookId(QUEUED);
        var reported = reviewOf(book, 2, "Reported.");
        var hidden = reviewOf(book, 1, "Hidden.");
        var untouched = reviewOf(book, 4, "Fine.");
        report(verifiedReader(), reported, "Spoils the ending.").then().statusCode(204);
        for (var reason : new String[] {"Spam.", "Abuse.", "Off topic."}) {
            report(verifiedReader(), hidden, reason).then().statusCode(204);
        }

        var queue = queue(admin()).then().statusCode(200);

        queue.body(entry(reported) + ".text", equalTo("Reported."))
                .body(entry(reported) + ".bookId", equalTo(book.toString()))
                .body(entry(reported) + ".reviewer.displayName", equalTo("Ada"))
                .body(entry(reported) + ".hidden", equalTo(false))
                .body(entry(reported) + ".reportCount", equalTo(1))
                .body(entry(reported) + ".reports.reason", contains("Spoils the ending."))
                .body(entry(hidden) + ".hidden", equalTo(true))
                .body(entry(hidden) + ".reportCount", equalTo(3))
                .body(entry(hidden) + ".reports.reason", containsInAnyOrder("Spam.", "Abuse.", "Off topic."))
                .body("content.id", not(hasItem(untouched.toString())));
    }

    @Test
    void anAdminCanRemoveAReview() {
        var book = bookId(REMOVED);
        var author = verifiedReader();
        shelve(author, book, "READ");
        var review = reviewId(post(author, book, review(1, "Remove me.", false)));
        reviewOf(book, 5, "Keep me.");
        report(verifiedReader(), review, "Abusive.").then().statusCode(204);
        awaitBook(admin(), book, 3.0f, 2);

        remove(admin(), review).then().statusCode(204);

        reviewsOf(admin(), book, Map.of()).then().body("content.text", contains("Keep me."));
        awaitBook(admin(), book, 5.0f, 1);
        queue(admin()).then().body("content.id", not(hasItem(review.toString())));
        given().auth().oauth2(author).when().get("/api/v1/me/reviews/{bookId}", book).then().statusCode(404);
        remove(admin(), review)
                .then().statusCode(404)
                .body("type", equalTo(TYPE_BASE + "review-not-found"));
    }

    @Test
    void anAdminCanRestoreAReviewAndDismissItsReports() {
        var book = bookId(RESTORED);
        var review = reviewOf(book, 1, "Unfairly reported.");
        reviewOf(book, 5, "Fine.");
        var reporters = new String[] {verifiedReader(), verifiedReader(), verifiedReader()};
        for (var reporter : reporters) {
            report(reporter, review, "Disagree.").then().statusCode(204);
        }
        awaitBook(admin(), book, 5.0f, 1);

        restore(admin(), review).then().statusCode(204);

        reviewsOf(admin(), book, Map.of()).then().body("content.text", hasItem("Unfairly reported."));
        awaitBook(admin(), book, 3.0f, 2);
        queue(admin()).then().body("content.id", not(hasItem(review.toString())));
        report(reporters[0], review, "Disagree again.").then().statusCode(204);
        queueEntry(review).then().body(entry(review) + ".reportCount", equalTo(1))
                .body(entry(review) + ".hidden", equalTo(false));
        restore(admin(), UUID.randomUUID())
                .then().statusCode(404)
                .body("type", equalTo(TYPE_BASE + "review-not-found"));
    }

    @Test
    void moderationIsForAdminsOnly() {
        var reader = verifiedReader();
        var review = reviewOf(QUEUED, 3);

        queue(reader).then().statusCode(403);
        remove(reader, review).then().statusCode(403);
        restore(reader, review).then().statusCode(403);
        given().when().get("/api/v1/admin/reviews/reported").then().statusCode(401);
    }

    private UUID reviewOf(String openLibraryKey, int rating) {
        return reviewOf(bookId(openLibraryKey), rating, null);
    }

    private UUID reviewOf(UUID book, int rating, String text) {
        var author = verifiedReader();
        shelve(author, book, "READ");
        return reviewId(post(author, book, review(rating, text, false)));
    }

    private static UUID reviewId(Response posted) {
        return UUID.fromString(posted.then().statusCode(201).extract().path("id"));
    }

    private static String entry(UUID review) {
        return "content.find { it.id == '" + review + "' }";
    }

    private Response queueEntry(UUID review) {
        return queue(admin()).then().statusCode(200).body("content.id", hasItem(review.toString()))
                .extract().response();
    }

    private static Response report(String token, UUID review, String reason) {
        var body = new HashMap<String, Object>();
        body.put("reason", reason);
        return given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(body)
                .when().post("/api/v1/reviews/{reviewId}/reports", review);
    }

    private static Response queue(String token) {
        return given()
                .auth().oauth2(token)
                .queryParam("size", 100)
                .when().get("/api/v1/admin/reviews/reported");
    }

    private static Response remove(String token, UUID review) {
        return given()
                .auth().oauth2(token)
                .when().delete("/api/v1/admin/reviews/{reviewId}", review);
    }

    private static Response restore(String token, UUID review) {
        return given()
                .auth().oauth2(token)
                .when().post("/api/v1/admin/reviews/{reviewId}/restore", review);
    }
}
