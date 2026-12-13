package com.alexkuchar.dogear.reviews;

import com.alexkuchar.dogear.Mailpit;
import com.alexkuchar.dogear.catalog.CatalogApiTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.net.URI;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.equalTo;

abstract class ReviewApiTest extends CatalogApiTest {

    private static final Pattern VERIFICATION_LINK = Pattern.compile("https://dogear\\.test/\\S+");
    private static final Map<Class<?>, String> ADMIN_TOKENS = new ConcurrentHashMap<>();

    @Autowired
    protected JdbcClient jdbc;

    @Autowired
    private Mailpit mailpit;

    @BeforeEach
    void importCatalogOnce() {
        if (!catalogImported()) {
            importCatalog(admin());
        }
    }

    protected String admin() {
        return ADMIN_TOKENS.computeIfAbsent(getClass(), testClass -> adminAccessToken());
    }

    private boolean catalogImported() {
        return jdbc.sql("""
                SELECT count(*) FROM batch_job_execution e
                JOIN batch_job_instance i ON i.job_instance_id = e.job_instance_id
                WHERE i.job_name = 'catalogImport' AND e.status = 'COMPLETED'
                """).query(Long.class).single() > 0;
    }

    protected static void awaitBook(String token, UUID bookId, float averageRating, int reviewCount) {
        await().atMost(Duration.ofSeconds(10)).pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> book(token, bookId).then().statusCode(200)
                        .body("averageRating", equalTo(averageRating))
                        .body("reviewCount", equalTo(reviewCount)));
    }

    protected static Response book(String token, UUID bookId) {
        return given()
                .auth().oauth2(token)
                .when().get("/api/v1/books/{id}", bookId);
    }

    protected String verifiedReader() {
        var email = uniqueEmail();
        registerUser(email);
        var matcher = VERIFICATION_LINK.matcher(mailpit.awaitMessageTo(email).text());
        assertThat(matcher.find()).isTrue();
        var link = URI.create(matcher.group());
        given().contentType(ContentType.JSON)
                .body(Map.of("token", link.getRawQuery().replaceFirst("^token=", "")))
                .when().post("/api/v1/auth/verify-email")
                .then().statusCode(200);
        return accessToken(email, PASSWORD);
    }

    protected static Map<String, Object> review(int rating, String text, boolean spoiler) {
        var review = new HashMap<String, Object>();
        review.put("rating", rating);
        review.put("text", text);
        review.put("spoiler", spoiler);
        return review;
    }

    protected static void shelve(String token, UUID bookId, String status) {
        given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(Map.of("bookId", bookId, "status", status, "totalPages", 300))
                .when().post("/api/v1/me/shelf")
                .then().statusCode(201);
    }

    protected static Response post(String token, UUID bookId, Map<String, Object> review) {
        return given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(review)
                .when().post("/api/v1/books/{bookId}/reviews", bookId);
    }

    protected static Response reviewsOf(String token, UUID bookId, Map<String, ?> query) {
        return given()
                .auth().oauth2(token)
                .queryParams(query)
                .when().get("/api/v1/books/{bookId}/reviews", bookId);
    }
}
