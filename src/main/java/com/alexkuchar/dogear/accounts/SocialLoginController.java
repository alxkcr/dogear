package com.alexkuchar.dogear.accounts;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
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
    private final AppleGrants appleGrants;
    private final SocialLogin socialLogin;
    private final RateLimiter rateLimiter;

    SocialLoginController(GoogleIdTokens googleIdTokens, AppleIdTokens appleIdTokens, AppleGrants appleGrants,
            SocialLogin socialLogin, RateLimiter rateLimiter) {
        this.googleIdTokens = googleIdTokens;
        this.appleIdTokens = appleIdTokens;
        this.appleGrants = appleGrants;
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
    AuthController.TokenResponse apple(@Valid @RequestBody AppleIdTokenRequest request, HttpServletRequest http) {
        rateLimiter.acquire(AuthRateLimits.SOCIAL_LOGIN_PER_IP, http.getRemoteAddr());
        var identity = appleIdTokens.verify(request);
        return AuthController.TokenResponse.of(appleGrants.redeem(request, identity, socialLogin::signIn));
    }
}
