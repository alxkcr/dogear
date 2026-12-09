package com.alexkuchar.dogear.accounts;

import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class AccountDeletion {

    private final UserRepository users;
    private final LinkedIdentityRepository identities;
    private final ProviderRefreshTokens providerRefreshTokens;
    private final ApplicationEventPublisher events;

    AccountDeletion(UserRepository users, LinkedIdentityRepository identities,
            ProviderRefreshTokens providerRefreshTokens, ApplicationEventPublisher events) {
        this.users = users;
        this.identities = identities;
        this.providerRefreshTokens = providerRefreshTokens;
        this.events = events;
    }

    @Transactional
    void delete(UUID userId) {
        users.lockById(userId).ifPresent(user -> {
            identities.findByUserIdOrderByCreatedAt(userId).forEach(providerRefreshTokens::discard);
            users.delete(user);
            events.publishEvent(new UserDeleted(userId));
        });
    }
}
