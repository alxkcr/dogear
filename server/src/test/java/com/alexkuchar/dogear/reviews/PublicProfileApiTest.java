package com.alexkuchar.dogear.reviews;

import com.alexkuchar.dogear.Mailpit;
import com.alexkuchar.dogear.MutableClock;
import com.alexkuchar.dogear.catalog.CatalogApiTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.net.URI;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

class PublicProfileApiTest extends CatalogApiTest {

    private static final Pattern VERIFICATION_LINK = Pattern.compile("https://dogear\\.test/\\S+");
    private static final String FIRST = "/works/OL100903W";
    private static final String SECOND = "/works/OL1026256W";
    private static final String THIRD = "/works/OL10263W";
    private static final String FOURTH = "/works/OL103134W";
    private static final String FIFTH = "/works/OL1037811W";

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
    void aPublicProfileShowsDisplayNameShelvesReviewsAndBooksReadPerYear() {
        var owner = verifiedReader();
        makePublic(owner);
        shelve(owner, bookId(SECOND), "READ");
        shelve(owner, bookId(FIRST), "READING");
        shelve(owner, bookId(THIRD), "WANT_TO_READ");
        shelve(owner, bookId(FOURTH), "DID_NOT_FINISH");
        postReview(owner, bookId(SECOND), "Call me Ishmael.");

        profile(userAccessToken(), userId(owner))
                .then().statusCode(200)
                .body("displayName", equalTo("Ada"))
                .body("shelves.READ.book.id", contains(bookId(SECOND).toString()))
                .body("shelves.READING.book.id", contains(bookId(FIRST).toString()))
                .body("shelves.WANT_TO_READ.book.id", contains(bookId(THIRD).toString()))
                .body("shelves.DID_NOT_FINISH.book.id", contains(bookId(FOURTH).toString()))
                .body("shelves.READ[0].book.title", notNullValue())
                .body("reviews.bookId", contains(bookId(SECOND).toString()))
                .body("reviews.text", contains("Call me Ishmael."))
                .body("reviews.rating", contains(4))
                .body("booksReadPerYear.year", contains(currentYear()))
                .body("booksReadPerYear.booksRead", contains(1));
    }

    @Test
    void aPublicProfileNeverShowsSessionsProgressOrEmail() {
        var owner = verifiedReader();
        makePublic(owner);
        var book = bookId(FIRST);
        shelve(owner, book, "READING");
        given().auth().oauth2(owner).contentType(ContentType.JSON)
                .body(Map.of("currentPage", 103))
                .when().post("/api/v1/me/shelf/{bookId}/progress", book)
                .then().statusCode(201);

        var body = profile(userAccessToken(), userId(owner)).then().statusCode(200).extract().asString();

        assertThat(body).doesNotContain("session", "progress", "currentPage", "totalPages", "percentage",
                "startedAt", "lastReadAt", "email", "@example.com");
    }

    @Test
    void hiddenReviewsAreLeftOff() {
        var owner = verifiedReader();
        makePublic(owner);
        var book = bookId(FIFTH);
        shelve(owner, book, "READ");
        var id = postReview(owner, book, "Hide me.");
        jdbc.sql("UPDATE reviews SET hidden = true WHERE id = ?::uuid").param(id).update();

        profile(userAccessToken(), userId(owner))
                .then().statusCode(200)
                .body("reviews", empty());
    }

    @Test
    void booksReadAreCountedByTheYearTheyWereFinished() {
        var email = uniqueEmail();
        var owner = verifiedReader(email);
        makePublic(owner);
        var firstYear = currentYear();
        shelve(owner, bookId(SECOND), "READ");
        shelve(owner, bookId(FIRST), "READ");

        clock.advance(Duration.ofDays(366));
        var later = accessToken(email, PASSWORD);
        shelve(later, bookId(FOURTH), "READ");

        profile(later, userId(later))
                .then().statusCode(200)
                .body("booksReadPerYear.year", contains(firstYear, firstYear + 1))
                .body("booksReadPerYear.booksRead", contains(2, 1));
    }

    @Test
    void aProfileWithNoBooksReadShowsTheCurrentYearAtZero() {
        var owner = verifiedReader();
        makePublic(owner);

        profile(owner, userId(owner))
                .then().statusCode(200)
                .body("shelves.READ", empty())
                .body("reviews", empty())
                .body("booksReadPerYear.year", contains(currentYear()))
                .body("booksReadPerYear.booksRead", contains(0));
    }

    @Test
    void privateAndNonexistentProfilesAreIndistinguishable() {
        var viewer = userAccessToken();
        var privateOwner = userAccessToken();

        var privateProfile = profile(viewer, userId(privateOwner)).then()
                .statusCode(404)
                .contentType("application/problem+json")
                .body("type", equalTo("https://api.usedogear.com/problems/profile-not-found"))
                .extract().jsonPath();
        var missingProfile = profile(viewer, UUID.randomUUID()).then()
                .statusCode(404)
                .contentType("application/problem+json")
                .extract().jsonPath();

        Map<String, Object> privateBody = privateProfile.getMap("");
        Map<String, Object> missingBody = missingProfile.getMap("");
        privateBody.remove("instance");
        missingBody.remove("instance");
        assertThat(privateBody).isEqualTo(missingBody);
    }

    @Test
    void switchingBackToPrivateHidesTheProfileImmediately() {
        var owner = verifiedReader();
        var viewer = userAccessToken();
        makePublic(owner);
        profile(viewer, userId(owner)).then().statusCode(200);

        changeVisibility(owner, "PRIVATE");

        profile(viewer, userId(owner)).then().statusCode(404);
    }

    @Test
    void aGuestOpensASharedProfileByTheIdTheOwnerSeesOnTheirOwnProfile() {
        var owner = verifiedReader();
        makePublic(owner);
        var sharedId = given().auth().oauth2(owner).when().get("/api/v1/me")
                .then().statusCode(200)
                .extract().<String>path("id");

        given().when().get("/api/v1/profiles/{userId}", sharedId)
                .then().statusCode(200)
                .body("displayName", equalTo("Ada"))
                .body("booksReadPerYear.booksRead", contains(0));
    }

    @Test
    void aGuestGetsTheSameNotFoundForPrivateAndUnknownProfiles() {
        var privateOwner = userAccessToken();

        given().when().get("/api/v1/profiles/{userId}", userId(privateOwner))
                .then().statusCode(404)
                .body("type", equalTo("https://api.usedogear.com/problems/profile-not-found"));
        given().when().get("/api/v1/profiles/{userId}", UUID.randomUUID())
                .then().statusCode(404)
                .body("type", equalTo("https://api.usedogear.com/problems/profile-not-found"));
    }

    private int currentYear() {
        return clock.instant().atZone(ZoneOffset.UTC).getYear();
    }

    private String verifiedReader() {
        return verifiedReader(uniqueEmail());
    }

    private String verifiedReader(String email) {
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

    private static void makePublic(String token) {
        changeVisibility(token, "PUBLIC");
    }

    private static void changeVisibility(String token, String visibility) {
        given().auth().oauth2(token).contentType(ContentType.JSON)
                .body(Map.of("visibility", visibility))
                .when().patch("/api/v1/me")
                .then().statusCode(200);
    }

    private static UUID userId(String token) {
        return UUID.fromString(given().auth().oauth2(token).when().get("/api/v1/test/me").asString());
    }

    private static void shelve(String token, UUID bookId, String status) {
        given().auth().oauth2(token).contentType(ContentType.JSON)
                .body(Map.of("bookId", bookId, "status", status, "totalPages", 300))
                .when().post("/api/v1/me/shelf")
                .then().statusCode(201);
    }

    private static String postReview(String token, UUID bookId, String text) {
        return given().auth().oauth2(token).contentType(ContentType.JSON)
                .body(Map.of("rating", 4, "text", text, "spoiler", false))
                .when().post("/api/v1/books/{bookId}/reviews", bookId)
                .then().statusCode(201)
                .extract().path("id");
    }

    private static Response profile(String token, UUID userId) {
        return given().auth().oauth2(token).when().get("/api/v1/profiles/{userId}", userId);
    }
}
