package com.alexkuchar.dogear.accounts;

import java.time.Duration;

final class AuthRateLimits {

    static final RateLimit LOGIN_PER_EMAIL = new RateLimit("login-email", 10, Duration.ofMinutes(15));
    static final RateLimit LOGIN_PER_IP = new RateLimit("login-ip", 50, Duration.ofMinutes(15));
    static final RateLimit SOCIAL_LOGIN_PER_IP = new RateLimit("social-login-ip", 50, Duration.ofMinutes(15));
    static final RateLimit REGISTRATION_PER_EMAIL = new RateLimit("registration-email", 5, Duration.ofHours(1));
    static final RateLimit REGISTRATION_PER_IP = new RateLimit("registration-ip", 20, Duration.ofHours(1));
    static final RateLimit VERIFICATION_RESEND_PER_EMAIL =
            new RateLimit("verification-resend-email", 3, Duration.ofHours(1));
    static final RateLimit VERIFICATION_RESEND_PER_IP =
            new RateLimit("verification-resend-ip", 20, Duration.ofHours(1));
    static final RateLimit PASSWORD_RESET_PER_EMAIL = new RateLimit("password-reset-email", 3, Duration.ofHours(1));
    static final RateLimit PASSWORD_RESET_PER_IP = new RateLimit("password-reset-ip", 20, Duration.ofHours(1));
    static final RateLimit PASSWORD_RESET_CONFIRM_PER_IP =
            new RateLimit("password-reset-confirm-ip", 20, Duration.ofHours(1));
    static final RateLimit PASSWORD_CHANGE_PER_USER = new RateLimit("password-change-user", 5, Duration.ofMinutes(15));

    private AuthRateLimits() {
    }
}
