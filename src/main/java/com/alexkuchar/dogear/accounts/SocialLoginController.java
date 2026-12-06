package com.alexkuchar.dogear.accounts;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(AuthController.BASE_PATH)
class SocialLoginController {

    static final String GOOGLE_PATH = "/oauth/google";
    static final String APPLE_PATH = "/oauth/apple";

    private final GoogleIdTokens googleIdTokens;
    private final AppleIdTokens appleIdTokens;
    private final AppleAuthorizationCodes appleAuthorizationCodes;
    private final SocialLogin socialLogin;
    private final RateLimiter rateLimiter;

    SocialLoginController(GoogleIdTokens googleIdTokens, AppleIdTokens appleIdTokens,
            AppleAuthorizationCodes appleAuthorizationCodes, SocialLogin socialLogin, RateLimiter rateLimiter) {
        this.googleIdTokens = googleIdTokens;
        this.appleIdTokens = appleIdTokens;
        this.appleAuthorizationCodes = appleAuthorizationCodes;
        this.socialLogin = socialLogin;
        this.rateLimiter = rateLimiter;
    }

    @SecurityRequirements
    @PostMapping(GOOGLE_PATH)
    AuthController.TokenResponse google(@Valid @RequestBody IdTokenRequest request, HttpServletRequest http) {
        rateLimiter.acquire(AuthRateLimits.SOCIAL_LOGIN_PER_IP, http.getRemoteAddr());
        return AuthController.TokenResponse.of(socialLogin.signIn(googleIdTokens.verify(request.idToken())));
    }

    @SecurityRequirements
    @PostMapping(APPLE_PATH)
    AuthController.TokenResponse apple(@Valid @RequestBody AppleSignInRequest request, HttpServletRequest http) {
        rateLimiter.acquire(AuthRateLimits.SOCIAL_LOGIN_PER_IP, http.getRemoteAddr());
        var identity = appleIdTokens.verify(request.idToken(), request.nonce(), request.name());
        var refreshToken = appleAuthorizationCodes.refreshTokenFor(request.authorizationCode(), identity.subject());
        return AuthController.TokenResponse.of(socialLogin.signIn(identity, refreshToken));
    }

    record AppleSignInRequest(@NotBlank @Size(max = 8192) String idToken,
            @NotBlank @Size(max = 1024) String authorizationCode,
            @Size(max = 256) String nonce,
            @Size(max = 200) String name) {

        @Override
        public String toString() {
            return "AppleSignInRequest[idToken=[REDACTED], authorizationCode=[REDACTED], nonce=[REDACTED], name="
                    + name + "]";
        }
    }

    record IdTokenRequest(@NotBlank @Size(max = 8192) String idToken) {

        @Override
        public String toString() {
            return "IdTokenRequest[idToken=[REDACTED]]";
        }
    }
}
