package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.MutableClock;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

class RateLimitingApiTest extends ApiTest {

    @Autowired
    private MutableClock clock;

    @Test
    void loginIsLimitedPerEmailAcrossClientAddresses() {
        var email = uniqueEmail();
        registerUser(email);
        for (var i = 0; i < AuthRateLimits.LOGIN_PER_EMAIL.attempts(); i++) {
            login(uniqueIp(), email, "wrong password!!").then().statusCode(401);
        }

        var retryAfter = login(uniqueIp(), email, PASSWORD).then().statusCode(429)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/too-many-requests"))
                .body("status", equalTo(429))
                .extract().header("Retry-After");

        assertThat(Long.parseLong(retryAfter))
                .isPositive()
                .isLessThanOrEqualTo(AuthRateLimits.LOGIN_PER_EMAIL.window().toSeconds());
    }

    @Test
    void loginIsLimitedPerClientAddressAcrossEmails() {
        var ip = uniqueIp();
        for (var i = 0; i < AuthRateLimits.LOGIN_PER_IP.attempts(); i++) {
            login(ip, uniqueEmail(), PASSWORD).then().statusCode(401);
        }

        login(ip, uniqueEmail(), PASSWORD).then().statusCode(429)
                .header("Retry-After", notNullValue());
        login(uniqueIp(), uniqueEmail(), PASSWORD).then().statusCode(401);
    }

    @Test
    void unknownAndRegisteredEmailsAreLimitedAlike() {
        var registered = uniqueEmail();
        registerUser(registered);
        var unknown = uniqueEmail();
        for (var i = 0; i < AuthRateLimits.LOGIN_PER_EMAIL.attempts(); i++) {
            login(uniqueIp(), registered, "wrong password!!");
            login(uniqueIp(), unknown, "wrong password!!");
        }

        var forRegistered = login(uniqueIp(), registered, PASSWORD).then().statusCode(429).extract();
        var forUnknown = login(uniqueIp(), unknown, PASSWORD).then().statusCode(429).extract();

        assertThat(forUnknown.asString()).isEqualTo(forRegistered.asString());
    }

    @Test
    void loginWorksAgainOnceTheWindowHasPassed() {
        var email = uniqueEmail();
        registerUser(email);
        for (var i = 0; i < AuthRateLimits.LOGIN_PER_EMAIL.attempts(); i++) {
            login(uniqueIp(), email, "wrong password!!");
        }
        login(uniqueIp(), email, PASSWORD).then().statusCode(429);

        clock.advance(AuthRateLimits.LOGIN_PER_EMAIL.window());

        login(uniqueIp(), email, PASSWORD).then().statusCode(200);
    }

    @Test
    void registrationIsLimitedPerEmailAcrossClientAddresses() {
        var email = uniqueEmail();
        for (var i = 0; i < AuthRateLimits.REGISTRATION_PER_EMAIL.attempts(); i++) {
            register(uniqueIp(), email).then().statusCode(200);
        }

        register(uniqueIp(), email).then().statusCode(429)
                .contentType("application/problem+json")
                .header("Retry-After", notNullValue());
    }

    @Test
    void registrationIsLimitedPerClientAddressAcrossEmails() {
        var ip = uniqueIp();
        for (var i = 0; i < AuthRateLimits.REGISTRATION_PER_IP.attempts(); i++) {
            register(ip, uniqueEmail()).then().statusCode(200);
        }

        register(ip, uniqueEmail()).then().statusCode(429)
                .header("Retry-After", notNullValue());

        clock.advance(AuthRateLimits.REGISTRATION_PER_IP.window());

        register(ip, uniqueEmail()).then().statusCode(200);
    }

    @Test
    void verificationResendIsLimitedPerEmailAcrossClientAddresses() {
        var email = uniqueEmail();
        for (var i = 0; i < AuthRateLimits.VERIFICATION_RESEND_PER_EMAIL.attempts(); i++) {
            resendVerification(uniqueIp(), email).then().statusCode(202);
        }

        var retryAfter = resendVerification(uniqueIp(), email.toUpperCase(Locale.ROOT)).then().statusCode(429)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/too-many-requests"))
                .extract().header("Retry-After");

        assertThat(Long.parseLong(retryAfter))
                .isPositive()
                .isLessThanOrEqualTo(AuthRateLimits.VERIFICATION_RESEND_PER_EMAIL.window().toSeconds());
    }

    @Test
    void verificationResendIsLimitedPerClientAddressAcrossEmails() {
        var ip = uniqueIp();
        for (var i = 0; i < AuthRateLimits.VERIFICATION_RESEND_PER_IP.attempts(); i++) {
            resendVerification(ip, uniqueEmail()).then().statusCode(202);
        }

        resendVerification(ip, uniqueEmail()).then().statusCode(429)
                .header("Retry-After", notNullValue());
        resendVerification(uniqueIp(), uniqueEmail()).then().statusCode(202);

        clock.advance(AuthRateLimits.VERIFICATION_RESEND_PER_IP.window());

        resendVerification(ip, uniqueEmail()).then().statusCode(202);
    }

    @Test
    void passwordResetRequestIsLimitedPerEmailAcrossClientAddresses() {
        var email = uniqueEmail();
        for (var i = 0; i < AuthRateLimits.PASSWORD_RESET_PER_EMAIL.attempts(); i++) {
            requestPasswordReset(uniqueIp(), email).then().statusCode(202);
        }

        requestPasswordReset(uniqueIp(), email.toUpperCase(Locale.ROOT)).then().statusCode(429)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/too-many-requests"))
                .header("Retry-After", notNullValue());

        clock.advance(AuthRateLimits.PASSWORD_RESET_PER_EMAIL.window());

        requestPasswordReset(uniqueIp(), email).then().statusCode(202);
    }

    @Test
    void passwordResetRequestIsLimitedPerClientAddressAcrossEmails() {
        var ip = uniqueIp();
        for (var i = 0; i < AuthRateLimits.PASSWORD_RESET_PER_IP.attempts(); i++) {
            requestPasswordReset(ip, uniqueEmail()).then().statusCode(202);
        }

        requestPasswordReset(ip, uniqueEmail()).then().statusCode(429)
                .header("Retry-After", notNullValue());
        requestPasswordReset(uniqueIp(), uniqueEmail()).then().statusCode(202);
    }

    @Test
    void passwordResetConfirmationIsLimitedPerClientAddress() {
        var ip = uniqueIp();
        for (var i = 0; i < AuthRateLimits.PASSWORD_RESET_CONFIRM_PER_IP.attempts(); i++) {
            confirmPasswordReset(ip).then().statusCode(400);
        }

        confirmPasswordReset(ip).then().statusCode(429)
                .header("Retry-After", notNullValue());
        confirmPasswordReset(uniqueIp()).then().statusCode(400);
    }

    private static Response requestPasswordReset(String ip, String email) {
        return given()
                .header("X-Forwarded-For", ip)
                .contentType(ContentType.JSON)
                .body(Map.of("email", email))
                .when().post("/api/v1/auth/password-reset");
    }

    private static Response confirmPasswordReset(String ip) {
        return given()
                .header("X-Forwarded-For", ip)
                .contentType(ContentType.JSON)
                .body(Map.of("token", "guessed-token", "newPassword", "purple elephant marmalade"))
                .when().post("/api/v1/auth/password-reset/confirm");
    }

    private static Response resendVerification(String ip, String email) {
        return given()
                .header("X-Forwarded-For", ip)
                .contentType(ContentType.JSON)
                .body(Map.of("email", email))
                .when().post("/api/v1/auth/verify-email/resend");
    }

    private static Response login(String ip, String email, String password) {
        return given()
                .header("X-Forwarded-For", ip)
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", password))
                .when().post("/api/v1/auth/login");
    }

    private static Response register(String ip, String email) {
        return given()
                .header("X-Forwarded-For", ip)
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", PASSWORD, "displayName", "Ada"))
                .when().post("/api/v1/auth/register");
    }
}
