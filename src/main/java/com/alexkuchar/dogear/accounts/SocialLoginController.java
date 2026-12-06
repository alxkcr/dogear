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

    private final GoogleIdTokens googleIdTokens;
    private final SocialLogin socialLogin;
    private final RateLimiter rateLimiter;

    SocialLoginController(GoogleIdTokens googleIdTokens, SocialLogin socialLogin, RateLimiter rateLimiter) {
        this.googleIdTokens = googleIdTokens;
        this.socialLogin = socialLogin;
        this.rateLimiter = rateLimiter;
    }

    @SecurityRequirements
    @PostMapping(GOOGLE_PATH)
    AuthController.TokenResponse google(@Valid @RequestBody IdTokenRequest request, HttpServletRequest http) {
        rateLimiter.acquire(AuthRateLimits.SOCIAL_LOGIN_PER_IP, http.getRemoteAddr());
        return AuthController.TokenResponse.of(socialLogin.signIn(googleIdTokens.verify(request.idToken())));
    }

    record IdTokenRequest(@NotBlank @Size(max = 8192) String idToken) {

        @Override
        public String toString() {
            return "IdTokenRequest[idToken=[REDACTED]]";
        }
    }
}
