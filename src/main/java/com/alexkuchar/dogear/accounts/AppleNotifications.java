package com.alexkuchar.dogear.accounts;

import com.nimbusds.jose.util.JSONObjectUtils;
import java.text.ParseException;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class AppleNotifications {

    private static final Logger LOG = LoggerFactory.getLogger(AppleNotifications.class);
    private static final Duration CLOCK_SKEW = Duration.ofMinutes(1);

    private final JwtDecoder decoder;
    private final UserRepository users;
    private final LinkedIdentityRepository identities;
    private final RefreshTokens refreshTokens;
    private final AccountDeletion accountDeletion;

    AppleNotifications(AppleProperties properties, Clock clock, UserRepository users,
            LinkedIdentityRepository identities, RefreshTokens refreshTokens, AccountDeletion accountDeletion) {
        var timestamps = new JwtTimestampValidator(CLOCK_SKEW);
        timestamps.setClock(clock);
        var decoder = NimbusJwtDecoder.withJwkSetUri(properties.jwkSetUri().toString())
                .jwsAlgorithm(SignatureAlgorithm.RS256)
                .build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                timestamps,
                new JwtClaimValidator<String>(JwtClaimNames.ISS, AppleIdTokens.ISSUER::equals),
                new JwtClaimValidator<List<String>>(JwtClaimNames.AUD,
                        audience -> audience != null && audience.contains(properties.clientId()))));
        this.decoder = decoder;
        this.users = users;
        this.identities = identities;
        this.refreshTokens = refreshTokens;
        this.accountDeletion = accountDeletion;
    }

    @Transactional
    void receive(String payload) {
        var event = verify(payload);
        identities.findByProviderAndSubject(IdentityProvider.APPLE, event.subject())
                .ifPresentOrElse(identity -> handle(event, identity),
                        () -> LOG.info("Apple notification {} for an unknown Apple user", event.type()));
    }

    private void handle(Event event, LinkedIdentity identity) {
        switch (event.type()) {
            case "consent-revoked" -> {
                identities.updateProviderRefreshToken(IdentityProvider.APPLE, identity.subject(), null);
                refreshTokens.revokeAllOf(identity.userId());
            }
            case "account-delete", "account-deleted" -> appleAccountDeleted(identity);
            case "email-enabled", "email-disabled" -> {
                if (event.email() != null) {
                    users.updateEmailDeliverable(identity.userId(), Registration.normalize(event.email()),
                            event.type().equals("email-enabled"));
                }
            }
            default -> LOG.info("Ignored Apple notification of type {}", event.type());
        }
    }

    private void appleAccountDeleted(LinkedIdentity identity) {
        var user = users.lockById(identity.userId()).orElseThrow();
        identities.updateProviderRefreshToken(IdentityProvider.APPLE, identity.subject(), null);
        if (user.passwordHash() == null && identities.countByUserId(user.id()) <= 1) {
            accountDeletion.delete(user.id());
        } else {
            identities.deleteById(identity.id());
        }
    }

    private Event verify(String payload) {
        try {
            var jwt = decoder.decode(payload);
            var events = eventsOf(jwt.getClaims().get("events"));
            var type = events.get("type");
            var subject = events.get("sub");
            if (!(type instanceof String typeName) || !(subject instanceof String subjectId) || subjectId.isBlank()) {
                throw new InvalidAppleNotificationException();
            }
            return new Event(typeName, subjectId, events.get("email") instanceof String email ? email : null);
        } catch (JwtException | ParseException exception) {
            throw new InvalidAppleNotificationException();
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> eventsOf(Object claim) throws ParseException {
        if (claim instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        if (claim instanceof String json) {
            return JSONObjectUtils.parse(json);
        }
        throw new InvalidAppleNotificationException();
    }

    private record Event(String type, String subject, String email) {
    }
}
