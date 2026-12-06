package com.alexkuchar.dogear.accounts;

import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class SocialLogin {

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
        var linked = identities.findByProviderAndSubject(identity.provider(), identity.subject())
                .flatMap(link -> users.findById(link.userId()));
        if (linked.isPresent()) {
            return sessions.start(linked.get());
        }
        var email = Registration.normalize(identity.email());
        users.insertVerifiedWithoutPasswordUnlessEmailTaken(UUID.randomUUID(), email, identity.name(),
                clock.instant());
        var user = users.findByEmail(email).orElseThrow();
        if (!user.emailVerified()) {
            users.verifyEmailAndDropPassword(user.id());
            refreshTokens.revokeAllOf(user.id());
        }
        identities.insertUnlessLinked(UUID.randomUUID(), user.id(), identity.provider().name(), identity.subject(),
                clock.instant());
        return sessions.start(user);
    }
}
