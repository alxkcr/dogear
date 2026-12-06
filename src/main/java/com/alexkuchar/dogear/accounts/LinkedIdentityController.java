package com.alexkuchar.dogear.accounts;

import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(LinkedIdentityController.IDENTITIES_PATH)
class LinkedIdentityController {

    static final String IDENTITIES_PATH = ProfileController.PROFILE_PATH + "/identities";

    private final IdentityLinks identityLinks;
    private final GoogleIdTokens googleIdTokens;
    private final AppleIdTokens appleIdTokens;
    private final AppleAuthorizationCodes appleAuthorizationCodes;

    LinkedIdentityController(IdentityLinks identityLinks, GoogleIdTokens googleIdTokens, AppleIdTokens appleIdTokens,
            AppleAuthorizationCodes appleAuthorizationCodes) {
        this.identityLinks = identityLinks;
        this.googleIdTokens = googleIdTokens;
        this.appleIdTokens = appleIdTokens;
        this.appleAuthorizationCodes = appleAuthorizationCodes;
    }

    @GetMapping
    List<IdentityResponse> identities(@AuthenticationPrincipal Jwt jwt) {
        return identityLinks.of(userId(jwt)).stream().map(IdentityResponse::of).toList();
    }

    @PostMapping("/google")
    ResponseEntity<IdentityResponse> linkGoogle(@Valid @RequestBody SocialLoginController.IdTokenRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return respond(identityLinks.link(userId(jwt), googleIdTokens.verify(request.idToken()), null));
    }

    @PostMapping("/apple")
    ResponseEntity<IdentityResponse> linkApple(
            @Valid @RequestBody SocialLoginController.AppleSignInRequest request, @AuthenticationPrincipal Jwt jwt) {
        var identity = appleIdTokens.verify(request.idToken(), request.nonce(), request.name());
        var refreshToken = appleAuthorizationCodes.refreshTokenFor(request.authorizationCode(), identity.subject());
        return respond(identityLinks.link(userId(jwt), identity, refreshToken));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unlink(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        identityLinks.unlink(userId(jwt), id);
    }

    private static ResponseEntity<IdentityResponse> respond(IdentityLinks.Link link) {
        return ResponseEntity.status(link.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(IdentityResponse.of(link.identity()));
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    record IdentityResponse(UUID id, IdentityProvider provider, Instant linkedAt) {

        static IdentityResponse of(LinkedIdentity identity) {
            return new IdentityResponse(identity.id(), identity.provider(), identity.createdAt());
        }
    }
}
