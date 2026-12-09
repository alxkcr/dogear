package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.Mailpit;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static com.alexkuchar.dogear.accounts.EmailVerificationApiTest.assertInvalidLink;
import static com.alexkuchar.dogear.accounts.EmailVerificationApiTest.follow;
import static com.alexkuchar.dogear.accounts.EmailVerificationApiTest.linkIn;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.hasItem;

class VerificationResendApiTest extends ApiTest {

    @Autowired
    private Mailpit mailpit;

    @Test
    void resendSendsANewLinkAndRetiresTheOldOne() {
        var email = uniqueEmail();
        registerUser(email);
        var firstLink = linkIn(mailpit.awaitMessageTo(email));

        resend(email.toUpperCase(Locale.ROOT)).then().statusCode(202);

        var secondLink = linkIn(mailpit.awaitMessagesTo(email, 2).getLast());
        assertThat(secondLink).isNotEqualTo(firstLink);
        assertInvalidLink(follow(firstLink));
        follow(secondLink).then().statusCode(200);
    }

    @Test
    void responseIsTheSameForUnknownVerifiedAndUnverifiedEmails() {
        var unverified = uniqueEmail();
        registerUser(unverified);
        mailpit.awaitMessageTo(unverified);
        var verified = uniqueEmail();
        registerUser(verified);
        follow(linkIn(mailpit.awaitMessageTo(verified))).then().statusCode(200);

        var forUnverified = resend(unverified);
        var forVerified = resend(verified);
        var forUnknown = resend(uniqueEmail());

        for (var response : new Response[] {forVerified, forUnknown}) {
            assertThat(response.statusCode()).isEqualTo(forUnverified.statusCode()).isEqualTo(202);
            assertThat(response.contentType()).isEqualTo(forUnverified.contentType());
            assertThat(response.body().asString()).isEqualTo(forUnverified.body().asString());
        }
    }

    @Test
    void sendsNothingToVerifiedOrUnknownEmails() {
        var verified = uniqueEmail();
        registerUser(verified);
        follow(linkIn(mailpit.awaitMessageTo(verified))).then().statusCode(200);
        var unknown = uniqueEmail();
        var unverified = uniqueEmail();
        registerUser(unverified);
        mailpit.awaitMessageTo(unverified);

        resend(verified).then().statusCode(202);
        resend(unknown).then().statusCode(202);
        resend(unverified).then().statusCode(202);

        mailpit.awaitMessagesTo(unverified, 2);
        await().during(Duration.ofSeconds(1)).atMost(Duration.ofSeconds(3)).untilAsserted(() -> {
            assertThat(mailpit.messagesTo(verified)).hasSize(1);
            assertThat(mailpit.messagesTo(unknown)).isEmpty();
        });
    }

    @Test
    void rejectsMalformedEmail() {
        resend("not-an-email")
                .then().statusCode(400)
                .contentType("application/problem+json")
                .body("errors.field", hasItem("email"));
    }

    private static Response resend(String email) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", email))
                .when().post("/api/v1/auth/verify-email/resend");
    }
}
