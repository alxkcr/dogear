package com.alexkuchar.dogear.accounts;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "linked_identities")
class LinkedIdentity {

    @Id
    private UUID id;

    private UUID userId;

    @Enumerated(EnumType.STRING)
    private IdentityProvider provider;

    private String subject;

    private Instant createdAt;

    private String providerRefreshToken;

    protected LinkedIdentity() {
    }

    UUID id() {
        return id;
    }

    UUID userId() {
        return userId;
    }

    IdentityProvider provider() {
        return provider;
    }

    String subject() {
        return subject;
    }

    String providerRefreshToken() {
        return providerRefreshToken;
    }

    Instant createdAt() {
        return createdAt;
    }
}
