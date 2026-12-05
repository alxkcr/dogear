package com.alexkuchar.dogear.accounts;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PasswordController {

    private final PasswordChange passwordChange;
    private final RateLimiter rateLimiter;

    PasswordController(PasswordChange passwordChange, RateLimiter rateLimiter) {
        this.passwordChange = passwordChange;
        this.rateLimiter = rateLimiter;
    }

    @PutMapping("/api/v1/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void change(@Valid @RequestBody ChangePasswordRequest request, @AuthenticationPrincipal Jwt jwt) {
        rateLimiter.acquire(AuthRateLimits.PASSWORD_CHANGE_PER_USER, jwt.getSubject());
        passwordChange.change(UUID.fromString(jwt.getSubject()), request.currentPassword(), request.newPassword());
    }

    record ChangePasswordRequest(@NotBlank String currentPassword, String newPassword) {

        @Override
        public String toString() {
            return "ChangePasswordRequest[currentPassword=[REDACTED], newPassword=[REDACTED]]";
        }
    }
}
