package com.alexkuchar.dogear.accounts;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT user FROM User user WHERE user.id = :id")
    Optional<User> lockById(UUID id);

    boolean existsByRole(Role role);

    @Transactional
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO users (id, email, display_name, password_hash, role, created_at)
            VALUES (:id, :email, :displayName, :passwordHash, :role, :createdAt)
            ON CONFLICT (email) DO NOTHING
            """)
    int insertUnlessEmailTaken(UUID id, String email, String displayName, String passwordHash, String role,
            Instant createdAt);

    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO users (id, email, display_name, role, created_at, email_verified)
            VALUES (:id, :email, :displayName, 'USER', :createdAt, true)
            ON CONFLICT (email) DO NOTHING
            """)
    int insertVerifiedWithoutPasswordUnlessEmailTaken(UUID id, String email, String displayName, Instant createdAt);

    @Modifying
    @Query("UPDATE User user SET user.emailVerified = true WHERE user.id = :id")
    void markEmailVerified(UUID id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE User user SET user.emailVerified = true, user.passwordHash = null WHERE user.id = :id")
    void verifyEmailAndDropPassword(UUID id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE User user SET user.passwordHash = :passwordHash WHERE user.id = :id")
    void updatePasswordHash(UUID id, String passwordHash);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE User user SET user.emailDeliverable = :deliverable WHERE user.id = :id AND user.email = :email")
    void updateEmailDeliverable(UUID id, String email, boolean deliverable);
}
