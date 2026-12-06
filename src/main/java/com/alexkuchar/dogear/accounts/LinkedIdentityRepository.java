package com.alexkuchar.dogear.accounts;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface LinkedIdentityRepository extends JpaRepository<LinkedIdentity, UUID> {

    Optional<LinkedIdentity> findByProviderAndSubject(IdentityProvider provider, String subject);

    List<LinkedIdentity> findByUserIdOrderByCreatedAt(UUID userId);

    long countByUserId(UUID userId);

    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO linked_identities (id, user_id, provider, subject, created_at)
            VALUES (:id, :userId, :provider, :subject, :createdAt)
            ON CONFLICT (provider, subject) DO NOTHING
            """)
    int insertUnlessLinked(UUID id, UUID userId, String provider, String subject, Instant createdAt);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE LinkedIdentity identity SET identity.providerRefreshToken = :refreshToken
            WHERE identity.provider = :provider AND identity.subject = :subject
            """)
    void updateProviderRefreshToken(IdentityProvider provider, String subject, String refreshToken);

    default void rememberRefreshToken(ProviderIdentity identity) {
        if (identity.refreshToken() != null) {
            updateProviderRefreshToken(identity.provider(), identity.subject(), identity.refreshToken());
        }
    }
}
