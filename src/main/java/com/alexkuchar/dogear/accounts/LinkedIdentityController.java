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
    private final AppleGrants appleGrants;

    LinkedIdentityController(IdentityLinks identityLinks, GoogleIdTokens googleIdTokens, AppleIdTokens appleIdTokens,
            AppleGrants appleGrants) {
        this.identityLinks = identityLinks;
        this.googleIdTokens = googleIdTokens;
        this.appleIdTokens = appleIdTokens;
        this.appleGrants = appleGrants;
    }

    @GetMapping
    List<IdentityResponse> identities(@AuthenticationPrincipal Jwt jwt) {
        return identityLinks.of(userId(jwt)).stream().map(IdentityResponse::of).toList();
    }

    @PostMapping("/google")
    ResponseEntity<IdentityResponse> linkGoogle(@Valid @RequestBody IdTokenRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return respond(identityLinks.link(userId(jwt), googleIdTokens.verify(request.idToken())));
    }

    @PostMapping("/apple")
    ResponseEntity<IdentityResponse> linkApple(@Valid @RequestBody AppleIdTokenRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        var identity = appleIdTokens.verify(request);
        identityLinks.ensureLinkable(userId(jwt), identity);
        return respond(identityLinks.link(userId(jwt), appleGrants.redeem(request, identity)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unlink(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        identityLinks.unlink(userId(jwt), id).ifPresent(appleGrants::revoke);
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
