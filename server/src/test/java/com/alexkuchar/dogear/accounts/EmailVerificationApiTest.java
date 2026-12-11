package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.Mailpit;
import com.alexkuchar.dogear.MutableClock;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

class EmailVerificationApiTest extends ApiTest {

    private static final Pattern LINK = Pattern.compile("https://dogear\\.test/\\S+");

    @Autowired
    private Mailpit mailpit;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private MutableClock clock;

    @Test
    void registrationSendsAWebsiteLinkWhoseTokenVerifiesTheEmail() {
        var email = uniqueEmail();
        registerUser(email);

        var message = mailpit.awaitMessageTo(email);

        assertThat(message.from()).isEqualTo("noreply@usedogear.com");
        assertThat(message.to()).containsExactly(email);
        assertThat(linkIn(message).toString()).startsWith("https://dogear.test/verify-email?token=");
        assertThat(isVerified(email)).isFalse();

        redeem(linkIn(message))
                .then().statusCode(200)
                .body("message", equalTo("Your email address is verified."));

        assertThat(isVerified(email)).isTrue();
    }

    @Test
    void requestingTheTokenWithGetVerifiesNothingAndLeavesTheLinkUsable() {
        var email = uniqueEmail();
        registerUser(email);
        var link = linkIn(mailpit.awaitMessageTo(email));

        given().queryParam("token", tokenIn(link)).when().get("/api/v1/auth/verify-email")
                .then().statusCode(401);

        assertThat(isVerified(email)).isFalse();
        redeem(link).then().statusCode(200);
        assertThat(isVerified(email)).isTrue();
    }

    @Test
    void linkWorksOnlyOnce() {
        var email = uniqueEmail();
        registerUser(email);
        var link = linkIn(mailpit.awaitMessageTo(email));
        redeem(link).then().statusCode(200);

        assertInvalidLink(redeem(link));
    }

    @Test
    void linkIsAcceptedJustBeforeTwentyFourHours() {
        var email = uniqueEmail();
        registerUser(email);
        var link = linkIn(mailpit.awaitMessageTo(email));

        clock.advance(Duration.ofHours(24).minusSeconds(5));

        redeem(link).then().statusCode(200);
        assertThat(isVerified(email)).isTrue();
    }

    @Test
    void linkExpiresAfterTwentyFourHours() {
        var email = uniqueEmail();
        registerUser(email);
        var link = linkIn(mailpit.awaitMessageTo(email));

        clock.advance(Duration.ofHours(24).plusSeconds(1));

        assertInvalidLink(redeem(link));
        assertThat(isVerified(email)).isFalse();
    }

    @Test
    void rejectsUnknownToken() {
        assertInvalidLink(redeem("not-a-real-token"));
    }

    @Test
    void rejectsMissingToken() {
        given().contentType(ContentType.JSON).body(Map.of())
                .when().post("/api/v1/auth/verify-email")
                .then().statusCode(400)
                .contentType("application/problem+json")
                .body("errors.field", hasItem("token"));
    }

    @Test
    void storesOnlyAHashOfTheToken() {
        var email = uniqueEmail();
        registerUser(email);
        var token = tokenIn(linkIn(mailpit.awaitMessageTo(email)));

        var stored = jdbc.sql("""
                        SELECT t.token_hash FROM email_verification_tokens t JOIN users u ON u.id = t.user_id
                        WHERE u.email = ?""")
                .param(email).query(String.class).single();

        assertThat(token).hasSizeGreaterThanOrEqualTo(43);
        assertThat(stored).isNotEqualTo(token).doesNotContain(token).hasSize(64);
    }

    @Test
    void unverifiedUserCanLogIn() {
        var email = uniqueEmail();
        registerUser(email);

        accessToken(email, PASSWORD);

        assertThat(isVerified(email)).isFalse();
    }

    static URI linkIn(Mailpit.Message message) {
        var matcher = LINK.matcher(message.text());
        assertThat(matcher.find()).as("verification link in %s", message.text()).isTrue();
        return URI.create(matcher.group());
    }

    static Response redeem(URI link) {
        return redeem(tokenIn(link));
    }

    private static Response redeem(String token) {
        return given().contentType(ContentType.JSON).body(Map.of("token", token))
                .when().post("/api/v1/auth/verify-email");
    }

    private static String tokenIn(URI link) {
        return link.getRawQuery().replaceFirst("^token=", "");
    }

    static void assertInvalidLink(Response response) {
        response.then().statusCode(400)
                .contentType("application/problem+json")
                .body("type", equalTo("https://api.usedogear.com/problems/invalid-verification-link"));
    }

    private boolean isVerified(String email) {
        return jdbc.sql("SELECT email_verified FROM users WHERE email = ?").param(email).query(Boolean.class).single();
    }
}
