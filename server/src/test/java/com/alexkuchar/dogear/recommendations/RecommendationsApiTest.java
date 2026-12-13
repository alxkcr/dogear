package com.alexkuchar.dogear.recommendations;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.Mailpit;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RecommendationsApiTest extends ApiTest {

    private static final Pattern VERIFICATION_LINK = Pattern.compile("https://dogear\\.test/\\S+");
    private static final String KEY_PREFIX = "/works/OL7777";
    private static final String DRAGONS = "zorbian dragons skyforge wyrmhold";
    private static final String SPIES = "vexmoor espionage cipherline duskwatch";

    private final Map<String, UUID> books = new LinkedHashMap<>();

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private Mailpit mailpit;

    @Autowired
    private ElasticsearchClient elasticsearch;

    @BeforeEach
    void seedBooksOnce() {
        if (!books.isEmpty()) {
            return;
        }
        seed("Zorbian Dawn", "FANTASY", DRAGONS, "Quillon Marsh", null, 0);
        seed("Zorbian Dusk", "FANTASY", DRAGONS, "Quillon Marsh", null, 0);
        seed("Zorbian Embers", "FANTASY", DRAGONS, "Quillon Marsh", null, 0);
        seed("Zorbian Ashes", "FANTASY", DRAGONS, "Quillon Marsh", null, 0);
        seed("Vexmoor Files", "THRILLER", SPIES, "Ravel Oakes", null, 0);
        seed("Vexmoor Ciphers", "THRILLER", SPIES, "Ravel Oakes", null, 0);
        seed("Vexmoor Shadows", "THRILLER", SPIES, "Ravel Oakes", null, 0);
        seed("Verses of Lumen", "POETRY", "lumen verses", "Ione Tamsk", 5.0, 100_000);
        seed("Odes of Lumen", "POETRY", "lumen odes", "Ione Tamsk", 4.9, 50_000);
        seed("Lumen Unread", "POETRY", "lumen unread", "Ione Tamsk", null, 0);
        seed("Roads of Lumen", "TRAVEL", "lumen roads", "Ione Tamsk", 5.0, 200_000);
        reindex();
    }

    @AfterAll
    void removeSeededBooks() throws IOException {
        var ids = books.values().stream().map(UUID::toString).toList();
        jdbc.sql("DELETE FROM reviews WHERE book_id IN (:ids)").param("ids", books.values()).update();
        jdbc.sql("DELETE FROM shelf_entries WHERE book_id IN (:ids)").param("ids", books.values()).update();
        jdbc.sql("DELETE FROM books WHERE open_library_key LIKE '" + KEY_PREFIX + "%'").update();
        jdbc.sql("DELETE FROM authors WHERE open_library_key LIKE '/authors/OL7777%'").update();
        elasticsearch.deleteByQuery(request -> request
                .index("books")
                .query(query -> query.ids(match -> match.values(ids)))
                .refresh(true));
    }

    @Test
    void recommendsBooksLikeTheOnesTheReaderLikedAndLeavesOutShelvedOnes() {
        var reader = verifiedReader();
        shelve(reader, "Zorbian Dawn", "READ");
        rate(reader, "Zorbian Dawn", 5);
        shelve(reader, "Zorbian Ashes", "WANT_TO_READ");

        var titles = titles(recommendations(reader, Map.of("size", 100)));

        assertThat(titles.subList(0, 2)).containsExactlyInAnyOrder("Zorbian Dusk", "Zorbian Embers");
        assertThat(titles).doesNotContain("Zorbian Dawn", "Zorbian Ashes");
    }

    @Test
    void booksLikeDislikedOnesRankBelowBooksLikeLikedOnes() {
        var control = verifiedReader();
        shelve(control, "Zorbian Dawn", "READ");
        shelve(control, "Vexmoor Files", "READ");
        rate(control, "Vexmoor Files", 5);
        var reader = verifiedReader();
        shelve(reader, "Zorbian Dawn", "READ");
        shelve(reader, "Vexmoor Files", "READ");
        rate(reader, "Vexmoor Files", 5);
        shelve(reader, "Vexmoor Ciphers", "DID_NOT_FINISH");

        var unpenalized = titles(recommendations(control, Map.of("size", 100)));
        var penalized = titles(recommendations(reader, Map.of("size", 100)));

        assertThat(unpenalized.subList(0, 5)).contains("Vexmoor Shadows");
        assertThat(penalized.subList(0, 3))
                .containsExactlyInAnyOrder("Zorbian Dusk", "Zorbian Embers", "Zorbian Ashes");
        assertThat(penalized).doesNotContain("Vexmoor Ciphers");
        assertThat(rank(penalized, "Vexmoor Shadows")).isGreaterThan(rank(unpenalized, "Vexmoor Shadows"));
    }

    @Test
    void lowRatingsCountAsDislikes() {
        var reader = verifiedReader();
        shelve(reader, "Zorbian Dawn", "READ");
        shelve(reader, "Vexmoor Files", "READ");
        shelve(reader, "Vexmoor Ciphers", "READ");
        rate(reader, "Vexmoor Ciphers", 1);

        var titles = titles(recommendations(reader, Map.of("size", 100)));

        assertThat(titles.subList(0, 3))
                .containsExactlyInAnyOrder("Zorbian Dusk", "Zorbian Embers", "Zorbian Ashes");
    }

    @Test
    void newReadersGetTopRatedBooksInTheirFavoriteGenres() {
        var reader = userAccessToken();
        favoriteGenres(reader, List.of("POETRY"));

        var titles = titles(recommendations(reader, Map.of("size", 100)));

        assertThat(titles.subList(0, 2)).containsExactly("Verses of Lumen", "Odes of Lumen");
        assertThat(titles).contains("Lumen Unread").doesNotContain("Roads of Lumen");
    }

    @Test
    void coldStartLeavesOutShelvedBooksToo() {
        var reader = verifiedReader();
        favoriteGenres(reader, List.of("POETRY"));
        shelve(reader, "Verses of Lumen", "WANT_TO_READ");
        shelve(reader, "Vexmoor Files", "DID_NOT_FINISH");

        var titles = titles(recommendations(reader, Map.of("size", 100)));

        assertThat(titles.getFirst()).isEqualTo("Odes of Lumen");
        assertThat(titles).doesNotContain("Verses of Lumen");
    }

    @Test
    void aGenreNarrowsRecommendationsToThatGenre() {
        var reader = verifiedReader();
        shelve(reader, "Zorbian Dawn", "READ");
        rate(reader, "Zorbian Dawn", 5);
        shelve(reader, "Zorbian Ashes", "WANT_TO_READ");

        var fantasy = recommendations(reader, Map.of("size", 100, "genre", "FANTASY"));
        var thrillers = recommendations(reader, Map.of("size", 100, "genre", "THRILLER"));

        assertThat(titles(fantasy)).contains("Zorbian Dusk", "Zorbian Embers").doesNotContain("Zorbian Ashes");
        assertThat(fantasy.<List<String>>getList("content.genres")).allMatch(genres -> genres.contains("FANTASY"));
        assertThat(thrillers.<List<String>>getList("content.genres")).allMatch(genres -> genres.contains("THRILLER"));
    }

    @Test
    void aGenreReplacesTheFavoriteGenresForNewReaders() {
        var reader = userAccessToken();
        favoriteGenres(reader, List.of("POETRY"));

        var travel = recommendations(reader, Map.of("size", 100, "genre", "TRAVEL"));

        assertThat(titles(travel)).contains("Roads of Lumen").doesNotContain("Verses of Lumen");
        assertThat(travel.<List<String>>getList("content.genres")).allMatch(genres -> genres.contains("TRAVEL"));
    }

    @Test
    void rejectsAnUnknownGenre() {
        given()
                .auth().oauth2(userAccessToken())
                .queryParam("genre", "WESTERN")
                .when().get("/api/v1/me/recommendations")
                .then().statusCode(400)
                .contentType("application/problem+json");
    }

    @Test
    void pagesThroughRecommendations() {
        var reader = userAccessToken();
        favoriteGenres(reader, List.of("POETRY"));

        var first = recommendations(reader, Map.of("size", 1));
        var second = recommendations(reader, Map.of("size", 1, "page", 1));

        assertThat(titles(first)).containsExactly("Verses of Lumen");
        assertThat(titles(second)).containsExactly("Odes of Lumen");
        assertThat(first.getInt("page.size")).isEqualTo(1);
        assertThat(first.getInt("page.number")).isZero();
        assertThat(first.getInt("page.totalElements")).isGreaterThanOrEqualTo(3);
    }

    @Test
    void recommendationsCarryTheBookAndItsRating() {
        var reader = userAccessToken();
        favoriteGenres(reader, List.of("POETRY"));

        Map<String, Object> first = recommendations(reader, Map.of("size", 1)).getMap("content[0]");

        assertThat(first).containsOnlyKeys(
                "id", "title", "authors", "firstPublishYear", "genres", "averageRating", "reviewCount");
        assertThat(first.get("id")).isEqualTo(books.get("Verses of Lumen").toString());
        assertThat(first.get("genres")).isEqualTo(List.of("POETRY"));
        assertThat(first.get("reviewCount")).isEqualTo(100_000);
    }

    @Test
    void rejectsPagesBeyondTheResultWindow() {
        given()
                .auth().oauth2(userAccessToken())
                .queryParam("page", 100)
                .queryParam("size", 100)
                .when().get("/api/v1/me/recommendations")
                .then().statusCode(400)
                .contentType("application/problem+json");
    }

    @Test
    void requiresAnAccessToken() {
        given()
                .when().get("/api/v1/me/recommendations")
                .then().statusCode(401);
    }

    private void seed(String title, String genre, String topic, String author, Double rating, int reviews) {
        var id = UUID.randomUUID();
        var suffix = String.format("%03d", books.size());
        var authorKey = "/authors/OL7777" + Math.abs(author.hashCode() % 1000) + "A";
        jdbc.sql("""
                INSERT INTO books (id, open_library_key, title, description, first_publish_year, subjects, source,
                                   created_at, updated_at, average_rating, review_count)
                VALUES (:id, :key, :title, :description, 2001, :subjects, 'SEED', now(), now(), :rating, :reviews)
                """)
                .param("id", id)
                .param("key", KEY_PREFIX + suffix + "W")
                .param("title", title)
                .param("description", "A tale of " + topic + ".")
                .param("subjects", topic.split(" "))
                .param("rating", rating)
                .param("reviews", reviews)
                .update();
        jdbc.sql("INSERT INTO book_genres (book_id, genre) VALUES (?, ?)").params(id, genre).update();
        jdbc.sql("""
                INSERT INTO authors (id, open_library_key, name, created_at, updated_at)
                VALUES (gen_random_uuid(), ?, ?, now(), now())
                ON CONFLICT (open_library_key) DO NOTHING
                """).params(authorKey, author).update();
        jdbc.sql("INSERT INTO book_authors (book_id, position, author_key) VALUES (?, 0, ?)")
                .params(id, authorKey).update();
        books.put(title, id);
    }

    private void reindex() {
        var admin = adminAccessToken();
        long id = await().atMost(Duration.ofSeconds(60)).pollInterval(Duration.ofMillis(500))
                .until(() -> given()
                        .auth().oauth2(admin)
                        .when().post("/api/v1/admin/search-reindex")
                        .then().extract().response(), response -> response.statusCode() == 202)
                .jsonPath().getLong("id");
        var status = await().atMost(Duration.ofSeconds(90)).pollInterval(Duration.ofMillis(200))
                .until(() -> given()
                                .auth().oauth2(admin)
                                .when().get("/api/v1/admin/jobs/{id}", id)
                                .then().statusCode(200)
                                .extract().jsonPath().getString("status"),
                        current -> !current.matches("STARTING|STARTED|STOPPING"));
        assertThat(status).isEqualTo("COMPLETED");
    }

    private String verifiedReader() {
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

    private void shelve(String token, String title, String status) {
        given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(Map.of("bookId", books.get(title), "status", status, "totalPages", 300))
                .when().post("/api/v1/me/shelf")
                .then().statusCode(201);
    }

    private void rate(String token, String title, int rating) {
        given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(Map.of("rating", rating, "spoiler", false))
                .when().post("/api/v1/books/{bookId}/reviews", books.get(title))
                .then().statusCode(201);
    }

    private static void favoriteGenres(String token, List<String> genres) {
        given()
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(Map.of("favoriteGenres", genres))
                .when().patch("/api/v1/me")
                .then().statusCode(200);
    }

    private static JsonPath recommendations(String token, Map<String, ?> params) {
        return given()
                .auth().oauth2(token)
                .queryParams(params)
                .when().get("/api/v1/me/recommendations")
                .then().statusCode(200)
                .extract().jsonPath();
    }

    private static List<String> titles(JsonPath page) {
        return new ArrayList<>(page.getList("content.title", String.class));
    }

    private static int rank(List<String> titles, String title) {
        var index = titles.indexOf(title);
        return index < 0 ? Integer.MAX_VALUE : index;
    }
}
