package com.alexkuchar.dogear.accounts;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class IdentityLinks {

    private final UserRepository users;
    private final LinkedIdentityRepository identities;
    private final ProviderRefreshTokens providerRefreshTokens;
    private final Clock clock;

    IdentityLinks(UserRepository users, LinkedIdentityRepository identities,
            ProviderRefreshTokens providerRefreshTokens, Clock clock) {
        this.users = users;
        this.identities = identities;
        this.providerRefreshTokens = providerRefreshTokens;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    List<LinkedIdentity> of(UUID userId) {
        return identities.findByUserIdOrderByCreatedAt(userId);
    }

    @Transactional(readOnly = true)
    void ensureLinkable(UUID userId, ProviderIdentity identity) {
        identities.findByProviderAndSubject(identity.provider(), identity.subject())
                .filter(existing -> !existing.userId().equals(userId))
                .ifPresent(existing -> {
                    throw new IdentityAlreadyLinkedException();
                });
    }

    @Transactional
    Link link(UUID userId, ProviderIdentity identity) {
        var inserted = identities.insertUnlessLinked(UUID.randomUUID(), userId, identity.provider().name(),
                identity.subject(), clock.instant());
        var existing = identities.findByProviderAndSubject(identity.provider(), identity.subject()).orElseThrow();
        if (!existing.userId().equals(userId)) {
            throw new IdentityAlreadyLinkedException();
        }
        providerRefreshTokens.remember(identity);
        return new Link(existing, inserted == 1);
    }

    @Transactional
    void unlink(UUID userId, UUID identityId) {
        var user = users.lockById(userId).orElseThrow(IdentityNotFoundException::new);
        var identity = identities.findById(identityId)
                .filter(candidate -> candidate.userId().equals(userId))
                .orElseThrow(IdentityNotFoundException::new);
        if (user.passwordHash() == null && identities.countByUserId(userId) <= 1) {
            throw new LastLoginMethodException();
        }
        identities.delete(identity);
        providerRefreshTokens.discard(identity);
    }

    record Link(LinkedIdentity identity, boolean created) {
    }
}
