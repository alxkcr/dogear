package com.alexkuchar.dogear.accounts;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(AuthController.BASE_PATH)
class AuthController {

    static final String BASE_PATH = "/api/v1/auth";
    static final String VERIFY_EMAIL_PATH = "/verify-email";
    static final String RESEND_VERIFICATION_PATH = VERIFY_EMAIL_PATH + "/resend";
    static final String PASSWORD_RESET_PATH = "/password-reset";
    static final String CONFIRM_PASSWORD_RESET_PATH = PASSWORD_RESET_PATH + "/confirm";

    private static final Message VERIFICATION_EMAIL_REQUESTED = new Message(
            "If an unverified account uses this email address, a new verification email is on its way.");
    private static final Message PASSWORD_RESET_REQUESTED = new Message(
            "If an account uses this email address, a password reset email is on its way.");

    private final Registration registration;
    private final Login login;
    private final Sessions sessions;
    private final RateLimiter rateLimiter;
    private final EmailVerification emailVerification;
    private final PasswordReset passwordReset;

    AuthController(Registration registration, Login login, Sessions sessions, RateLimiter rateLimiter,
            EmailVerification emailVerification, PasswordReset passwordReset) {
        this.registration = registration;
        this.login = login;
        this.sessions = sessions;
        this.rateLimiter = rateLimiter;
        this.emailVerification = emailVerification;
        this.passwordReset = passwordReset;
    }

    @InitBinder("registerRequest")
    void checkPasswordStrength(WebDataBinder binder) {
        binder.addValidators(new StrongPasswordValidator());
    }

    @SecurityRequirements
    @PostMapping("/register")
    RegistrationReceived register(@Valid @RequestBody RegisterRequest request, HttpServletRequest http) {
        throttle(http, request.email(), AuthRateLimits.REGISTRATION_PER_IP, AuthRateLimits.REGISTRATION_PER_EMAIL);
        registration.register(request.email(), request.password(), request.displayName(), Role.USER);
        return RegistrationReceived.INSTANCE;
    }

    @SecurityRequirements
    @PostMapping("/login")
    TokenResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        throttle(http, request.email(), AuthRateLimits.LOGIN_PER_IP, AuthRateLimits.LOGIN_PER_EMAIL);
        return TokenResponse.of(login.login(request.email(), request.password()));
    }

    @SecurityRequirements
    @PostMapping("/refresh")
    TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return TokenResponse.of(sessions.refresh(request.refreshToken()));
    }

    @SecurityRequirements
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@Valid @RequestBody RefreshRequest request) {
        sessions.end(request.refreshToken());
    }

    @SecurityRequirements
    @PostMapping(VERIFY_EMAIL_PATH)
    Message verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        emailVerification.verify(request.token());
        return new Message("Your email address is verified.");
    }

    @SecurityRequirements
    @PostMapping(RESEND_VERIFICATION_PATH)
    @ResponseStatus(HttpStatus.ACCEPTED)
    Message resendVerificationEmail(@Valid @RequestBody ResendVerificationRequest request, HttpServletRequest http) {
        throttle(http, request.email(), AuthRateLimits.VERIFICATION_RESEND_PER_IP,
                AuthRateLimits.VERIFICATION_RESEND_PER_EMAIL);
        emailVerification.requestNewEmail(request.email());
        return VERIFICATION_EMAIL_REQUESTED;
    }

    @SecurityRequirements
    @PostMapping(PASSWORD_RESET_PATH)
    @ResponseStatus(HttpStatus.ACCEPTED)
    Message requestPasswordReset(@Valid @RequestBody PasswordResetRequest request, HttpServletRequest http) {
        throttle(http, request.email(), AuthRateLimits.PASSWORD_RESET_PER_IP, AuthRateLimits.PASSWORD_RESET_PER_EMAIL);
        passwordReset.request(request.email());
        return PASSWORD_RESET_REQUESTED;
    }

    @SecurityRequirements
    @PostMapping(CONFIRM_PASSWORD_RESET_PATH)
    Message confirmPasswordReset(@Valid @RequestBody ConfirmPasswordResetRequest request, HttpServletRequest http) {
        rateLimiter.acquire(AuthRateLimits.PASSWORD_RESET_CONFIRM_PER_IP, http.getRemoteAddr());
        passwordReset.confirm(request.token(), request.newPassword());
        return new Message("Your password is changed. Log in with your new password.");
    }

    private void throttle(HttpServletRequest http, String email, RateLimit perAddress, RateLimit perEmail) {
        rateLimiter.acquire(perAddress, http.getRemoteAddr());
        rateLimiter.acquire(perEmail, Registration.normalize(email));
    }

    record Message(String message) {
    }

    record VerifyEmailRequest(@NotBlank @Size(max = 128) String token) {

        @Override
        public String toString() {
            return "VerifyEmailRequest[token=[REDACTED]]";
        }
    }

    record ResendVerificationRequest(@NotBlank @Email @Size(max = 254) String email) {
    }

    record PasswordResetRequest(@NotBlank @Email @Size(max = 254) String email) {
    }

    record ConfirmPasswordResetRequest(@NotBlank @Size(max = 128) String token, String newPassword) {

        @Override
        public String toString() {
            return "ConfirmPasswordResetRequest[token=[REDACTED], newPassword=[REDACTED]]";
        }
    }

    record RegisterRequest(
            @NotBlank @Email @Size(max = 254) String email,
            String password,
            @NotBlank @Size(max = 50) String displayName) {

        @Override
        public String toString() {
            return "RegisterRequest[email=" + email + ", password=[REDACTED], displayName=" + displayName + "]";
        }
    }

    record RegistrationReceived(String message) {

        static final RegistrationReceived INSTANCE =
                new RegistrationReceived(
                        "Registration received. If the email address can be used, you can now log in with it.");
    }

    record LoginRequest(@NotBlank String email, @NotBlank String password) {

        @Override
        public String toString() {
            return "LoginRequest[email=" + email + ", password=[REDACTED]]";
        }
    }

    record RefreshRequest(@NotBlank @Size(max = 128) String refreshToken) {

        @Override
        public String toString() {
            return "RefreshRequest[refreshToken=[REDACTED]]";
        }
    }

    record TokenResponse(String accessToken, String tokenType, long expiresIn, String refreshToken,
            long refreshExpiresIn) {

        static TokenResponse of(TokenPair pair) {
            return new TokenResponse(pair.accessToken().value(), "Bearer", pair.accessToken().timeToLive().toSeconds(),
                    pair.refreshToken().value(), pair.refreshToken().timeToLive().toSeconds());
        }

        @Override
        public String toString() {
            return "TokenResponse[accessToken=[REDACTED], tokenType=" + tokenType + ", expiresIn=" + expiresIn
                    + ", refreshToken=[REDACTED], refreshExpiresIn=" + refreshExpiresIn + "]";
        }
    }
}
