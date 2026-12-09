package com.alexkuchar.dogear.accounts;

import com.nimbusds.jose.util.JSONObjectUtils;
import java.text.ParseException;
import java.time.Clock;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class AppleNotifications {

    private static final Logger LOG = LoggerFactory.getLogger(AppleNotifications.class);

    private final JwtDecoder decoder;
    private final UserRepository users;
    private final LinkedIdentityRepository identities;
    private final RefreshTokens refreshTokens;
    private final AccountDeletion accountDeletion;

    AppleNotifications(AppleProperties properties, Clock clock, UserRepository users,
            LinkedIdentityRepository identities, RefreshTokens refreshTokens, AccountDeletion accountDeletion) {
        this.decoder = AppleIdTokens.decoder(properties, clock, false, jwt -> OAuth2TokenValidatorResult.success());
        this.users = users;
        this.identities = identities;
        this.refreshTokens = refreshTokens;
        this.accountDeletion = accountDeletion;
    }

    AppleNotification verify(String payload) {
        try {
            var events = eventsOf(decoder.decode(payload).getClaims().get("events"));
            if (!(events.get("type") instanceof String type) || !(events.get("sub") instanceof String subject)
                    || subject.isBlank()) {
                throw new InvalidAppleNotificationException();
            }
            return new AppleNotification(AppleNotification.Type.of(type), subject,
                    events.get("email") instanceof String email ? email : null);
        } catch (JwtException | ParseException exception) {
            throw new InvalidAppleNotificationException();
        }
    }

    @Transactional
    void apply(AppleNotification notification) {
        identities.findByProviderAndSubject(IdentityProvider.APPLE, notification.subject())
                .ifPresentOrElse(identity -> apply(notification, identity),
                        () -> LOG.info("Apple notification {} for an unknown Apple user", notification.type()));
    }

    private void apply(AppleNotification notification, LinkedIdentity identity) {
        switch (notification.type()) {
            case CONSENT_REVOKED -> {
                identities.updateProviderRefreshToken(IdentityProvider.APPLE, identity.subject(), null);
                refreshTokens.revokeAllOf(identity.userId());
            }
            case ACCOUNT_DELETED -> appleAccountDeleted(identity);
            case EMAIL_ENABLED, EMAIL_DISABLED -> {
                if (notification.email() != null) {
                    users.updateEmailDeliverable(identity.userId(), Registration.normalize(notification.email()),
                            notification.type() == AppleNotification.Type.EMAIL_ENABLED);
                }
            }
            case UNKNOWN -> LOG.info("Ignored an Apple notification of an unknown type");
        }
    }

    private void appleAccountDeleted(LinkedIdentity identity) {
        var user = users.lockById(identity.userId()).orElseThrow();
        identities.updateProviderRefreshToken(IdentityProvider.APPLE, identity.subject(), null);
        if (identities.isOnlyLoginMethod(user)) {
            accountDeletion.delete(user.id());
        } else {
            identities.deleteById(identity.id());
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
}
