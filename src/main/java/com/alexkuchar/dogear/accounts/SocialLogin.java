package com.alexkuchar.dogear.accounts;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class SocialLogin {

    private static final int MAX_DISPLAY_NAME_LENGTH = 50;

    private final UserRepository users;
    private final LinkedIdentityRepository identities;
    private final RefreshTokens refreshTokens;
    private final Sessions sessions;
    private final Clock clock;

    SocialLogin(UserRepository users, LinkedIdentityRepository identities, RefreshTokens refreshTokens,
            Sessions sessions, Clock clock) {
        this.users = users;
        this.identities = identities;
        this.refreshTokens = refreshTokens;
        this.sessions = sessions;
        this.clock = clock;
    }

    @Transactional
    TokenPair signIn(ProviderIdentity identity) {
        return signIn(identity, null);
    }

    @Transactional
    TokenPair signIn(ProviderIdentity identity, String providerRefreshToken) {
        var session = startSession(identity);
        if (providerRefreshToken != null) {
            identities.updateProviderRefreshToken(identity.provider(), identity.subject(), providerRefreshToken);
        }
        return session;
    }

    private TokenPair startSession(ProviderIdentity identity) {
        var linked = linkedUser(identity);
        if (linked.isPresent()) {
            return sessions.start(linked.get());
        }
        if (!identity.emailVerified() || identity.email() == null) {
            throw new UnverifiedProviderEmailException();
        }
        var email = Registration.normalize(identity.email());
        users.insertVerifiedWithoutPasswordUnlessEmailTaken(UUID.randomUUID(), email, displayName(identity, email),
                clock.instant());
        var user = users.findByEmail(email).orElseThrow();
        if (!user.emailVerified()) {
            users.verifyEmailAndDropPassword(user.id());
            refreshTokens.revokeAllOf(user.id());
        }
        var inserted = identities.insertUnlessLinked(UUID.randomUUID(), user.id(), identity.provider().name(),
                identity.subject(), clock.instant());
        if (inserted == 0) {
            return sessions.start(linkedUser(identity).orElseThrow());
        }
        return sessions.start(user);
    }

    private Optional<User> linkedUser(ProviderIdentity identity) {
        return identities.findByProviderAndSubject(identity.provider(), identity.subject())
                .flatMap(link -> users.findById(link.userId()));
    }

    private static String displayName(ProviderIdentity identity, String email) {
        var name = identity.name() == null || identity.name().isBlank()
                ? email.substring(0, email.indexOf('@'))
                : identity.name().strip();
        return name.codePointCount(0, name.length()) <= MAX_DISPLAY_NAME_LENGTH
                ? name
                : name.substring(0, name.offsetByCodePoints(0, MAX_DISPLAY_NAME_LENGTH)).strip();
    }
}
