package com.alexkuchar.dogear.accounts;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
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

    @SecurityRequirements
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    RegisteredUser register(@Valid @RequestBody RegisterRequest request) {
        var user = registration.register(request.email(), request.password(), request.displayName(), Role.USER);
        return new RegisteredUser(user.id(), user.email(), user.displayName());
    }

    @SecurityRequirements
    @PostMapping("/login")
    TokenResponse login(@Valid @RequestBody LoginRequest request) {
        var token = login.login(request.email(), request.password());
        return new TokenResponse(token.value(), "Bearer", token.timeToLive().toSeconds());
    }

    record RegisterRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @StrongPassword String password,
            @NotBlank @Size(max = 50) String displayName) {
    }

    record RegisteredUser(UUID id, String email, String displayName) {
    }

    record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    record TokenResponse(String accessToken, String tokenType, long expiresIn) {
    }
}
