package com.alexkuchar.dogear.accounts;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PasswordReset {

    static final Duration LINK_LIFETIME = Duration.ofHours(24);

    private final JdbcClient jdbc;
    private final UserRepository users;
    private final Passwords passwords;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    PasswordReset(JdbcClient jdbc, UserRepository users, Passwords passwords,
            ApplicationEventPublisher events, Clock clock) {
        this.jdbc = jdbc;
        this.users = users;
        this.passwords = passwords;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    void request(String email) {
        users.findByEmail(Registration.normalize(email))
                .ifPresent(user -> events.publishEvent(new PasswordResetRequested(user.id())));
    }

    @Transactional
    String issueToken(UUID userId) {
        var token = OpaqueTokens.generate();
        jdbc.sql("DELETE FROM password_reset_tokens WHERE user_id = ?").param(userId).update();
        jdbc.sql("INSERT INTO password_reset_tokens (token_hash, user_id, expires_at) VALUES (?, ?, ?)")
                .params(OpaqueTokens.hash(token), userId,
                        OffsetDateTime.ofInstant(clock.instant().plus(LINK_LIFETIME), ZoneOffset.UTC))
                .update();
        return token;
    }

    @Transactional
    void confirm(String token, String newPassword) {
        var claimed = jdbc.sql("DELETE FROM password_reset_tokens WHERE token_hash = ? RETURNING user_id, expires_at")
                .param(OpaqueTokens.hash(token))
                .query((row, number) -> new ClaimedToken(row.getObject("user_id", UUID.class),
                        row.getObject("expires_at", OffsetDateTime.class).toInstant()))
                .optional()
                .filter(candidate -> clock.instant().isBefore(candidate.expiresAt()))
                .orElseThrow(InvalidResetLinkException::new);
        var user = users.findById(claimed.userId()).orElseThrow(InvalidResetLinkException::new);
        passwords.replace(user, newPassword);
    }

    private record ClaimedToken(UUID userId, Instant expiresAt) {
    }
}
