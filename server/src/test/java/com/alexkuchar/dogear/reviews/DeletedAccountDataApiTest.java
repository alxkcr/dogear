package com.alexkuchar.dogear.reviews;

import io.restassured.http.ContentType;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;

class DeletedAccountDataApiTest extends ReviewApiTest {

    private static final String REVIEWED = "/works/OL1052133W";

    @Test
    void deletingAnAccountRemovesItsReadingReviewsAndReportsAndRecomputesTheRating() {
        var book = bookId(REVIEWED);
        var leaving = verifiedReader();
        var leavingId = userIdBehind(leaving);
        shelve(leaving, book, "READING");
        post(leaving, book, review(1, "Not for me.", false)).then().statusCode(201);
        var staying = verifiedReader();
        shelve(staying, book, "READ");
        String kept = post(staying, book, review(5, "Lovely.", false)).then().statusCode(201).extract().path("id");
        given().auth().oauth2(leaving).contentType(ContentType.JSON).body(Map.of("reason", "Spam."))
                .when().post("/api/v1/reviews/{reviewId}/reports", kept)
                .then().statusCode(204);
        awaitBook(admin(), book, 3.0f, 2);
        var sessions = jdbc.sql("""
                SELECT s.id FROM reading_sessions s JOIN shelf_entries e ON e.id = s.shelf_entry_id
                WHERE e.user_id = ?""").param(leavingId).query(UUID.class).list();
        assertThat(sessions).isNotEmpty();

        given().auth().oauth2(leaving).when().delete("/api/v1/me").then().statusCode(204);

        awaitBook(admin(), book, 5.0f, 1);
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            assertThat(count("SELECT count(*) FROM shelf_entries WHERE user_id = ?", leavingId)).isZero();
            assertThat(count("SELECT count(*) FROM reviews WHERE user_id = ?", leavingId)).isZero();
            assertThat(count("SELECT count(*) FROM review_reports WHERE reporter_id = ?", leavingId)).isZero();
        });
        assertThat(jdbc.sql("SELECT count(*) FROM reading_sessions WHERE id = ANY(?)")
                .param(sessions.toArray(UUID[]::new)).query(Long.class).single()).isZero();
        reviewsOf(admin(), book, Map.of()).then().statusCode(200).body("content.text", contains("Lovely."));
    }

    private long count(String sql, UUID userId) {
        return jdbc.sql(sql).param(userId).query(Long.class).single();
    }

    private static UUID userIdBehind(String accessToken) {
        return UUID.fromString(given().auth().oauth2(accessToken)
                .when().get("/api/v1/test/me")
                .then().statusCode(200)
                .extract().asString());
    }
}
