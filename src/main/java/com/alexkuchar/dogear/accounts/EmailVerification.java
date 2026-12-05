package com.alexkuchar.dogear.accounts;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class EmailVerification {

    static final Duration LINK_LIFETIME = Duration.ofHours(24);

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int TOKEN_BYTES = 32;

    private final JdbcClient jdbc;
    private final UserRepository users;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    EmailVerification(JdbcClient jdbc, UserRepository users, ApplicationEventPublisher events, Clock clock) {
        this.jdbc = jdbc;
        this.users = users;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    String issueToken(UUID userId) {
        var token = newToken();
        jdbc.sql("DELETE FROM email_verification_tokens WHERE user_id = ?").param(userId).update();
        jdbc.sql("INSERT INTO email_verification_tokens (token_hash, user_id, expires_at) VALUES (?, ?, ?)")
                .params(hash(token), userId, OffsetDateTime.ofInstant(clock.instant().plus(LINK_LIFETIME), ZoneOffset.UTC))
                .update();
        return token;
    }

    @Transactional
    void verify(String token) {
        var claimed = jdbc.sql("DELETE FROM email_verification_tokens WHERE token_hash = ? RETURNING user_id, expires_at")
                .param(hash(token))
                .query((row, number) -> new ClaimedToken(row.getObject("user_id", UUID.class),
                        row.getObject("expires_at", OffsetDateTime.class).toInstant()))
                .optional()
                .filter(candidate -> clock.instant().isBefore(candidate.expiresAt()))
                .orElseThrow(InvalidVerificationLinkException::new);
        users.markEmailVerified(claimed.userId());
    }

    @Transactional
    void requestNewEmail(String email) {
        users.findByEmail(Registration.normalize(email))
                .filter(user -> !user.emailVerified())
                .ifPresent(user -> events.publishEvent(new VerificationEmailRequested(user.id())));
    }

    private static String newToken() {
        var bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String token) {
        try {
            var digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private record ClaimedToken(UUID userId, Instant expiresAt) {
    }
}
