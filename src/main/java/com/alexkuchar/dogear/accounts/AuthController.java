package com.alexkuchar.dogear.accounts;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

    private final Registration registration;
    private final Login login;

    AuthController(Registration registration, Login login) {
        this.registration = registration;
        this.login = login;
    }

    @InitBinder("registerRequest")
    void checkPasswordStrength(WebDataBinder binder) {
        binder.addValidators(new StrongPasswordValidator());
    }

    @SecurityRequirements
    @PostMapping("/register")
    RegistrationReceived register(@Valid @RequestBody RegisterRequest request) {
        registration.register(request.email(), request.password(), request.displayName(), Role.USER);
        return RegistrationReceived.INSTANCE;
    }

    @SecurityRequirements
    @PostMapping("/login")
    TokenResponse login(@Valid @RequestBody LoginRequest request) {
        var token = login.login(request.email(), request.password());
        return new TokenResponse(token.value(), "Bearer", token.timeToLive().toSeconds());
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

    record TokenResponse(String accessToken, String tokenType, long expiresIn) {

        @Override
        public String toString() {
            return "TokenResponse[accessToken=[REDACTED], tokenType=" + tokenType + ", expiresIn=" + expiresIn + "]";
        }
    }
}
