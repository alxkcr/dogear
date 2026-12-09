package com.alexkuchar.dogear.accounts;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
class ProviderRefreshTokens {

    private final LinkedIdentityRepository identities;
    private final ApplicationEventPublisher events;

    ProviderRefreshTokens(LinkedIdentityRepository identities, ApplicationEventPublisher events) {
        this.identities = identities;
        this.events = events;
    }

    void remember(ProviderIdentity identity) {
        if (identity.refreshToken() == null) {
            return;
        }
        identities.findByProviderAndSubject(identity.provider(), identity.subject())
                .filter(linked -> linked.providerRefreshToken() != null
                        && !linked.providerRefreshToken().equals(identity.refreshToken()))
                .ifPresent(this::discard);
        identities.updateProviderRefreshToken(identity.provider(), identity.subject(), identity.refreshToken());
    }

    void discard(LinkedIdentity identity) {
        if (identity.providerRefreshToken() != null) {
            events.publishEvent(new ProviderRefreshTokenDiscarded(identity.provider(), identity.providerRefreshToken()));
        }
    }
}
