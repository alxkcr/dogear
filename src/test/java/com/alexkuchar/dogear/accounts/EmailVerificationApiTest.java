package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.Mailpit;
import java.net.URI;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

class EmailVerificationApiTest extends ApiTest {

    private static final Pattern LINK = Pattern.compile("https://dogear\\.test/\\S+");

    @Autowired
    private Mailpit mailpit;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void registrationSendsAVerificationLinkThatVerifiesTheEmail() {
        var email = uniqueEmail();
        registerUser(email);

        var message = mailpit.awaitMessageTo(email);

        assertThat(message.from()).isEqualTo("noreply@alexkuchar.com");
        assertThat(message.to()).containsExactly(email);
        assertThat(isVerified(email)).isFalse();

        follow(linkIn(message))
                .then().statusCode(200)
                .body("message", equalTo("Your email address is verified."));

        assertThat(isVerified(email)).isTrue();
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

    static io.restassured.response.Response follow(URI link) {
        return given().urlEncodingEnabled(false).when().get(link.getRawPath() + "?" + link.getRawQuery());
    }

    private boolean isVerified(String email) {
        return jdbc.sql("SELECT email_verified FROM users WHERE email = ?").param(email).query(Boolean.class).single();
    }
}
