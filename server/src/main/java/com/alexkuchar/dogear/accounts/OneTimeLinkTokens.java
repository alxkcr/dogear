package com.alexkuchar.dogear.accounts;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

final class OneTimeLinkTokens {

    static final Duration LIFETIME = Duration.ofHours(24);

    private final String table;
    private final JdbcClient jdbc;
    private final Clock clock;

    OneTimeLinkTokens(String table, JdbcClient jdbc, Clock clock) {
        this.table = table;
        this.jdbc = jdbc;
        this.clock = clock;
    }

    String issue(UUID userId) {
        var token = OpaqueTokens.generate();
        retireAllOf(userId);
        jdbc.sql("INSERT INTO " + table + " (token_hash, user_id, expires_at) VALUES (?, ?, ?)")
                .params(OpaqueTokens.hash(token), userId,
                        OffsetDateTime.ofInstant(clock.instant().plus(LIFETIME), ZoneOffset.UTC))
                .update();
        return token;
    }

    Optional<UUID> claim(String token) {
        return jdbc.sql("DELETE FROM " + table + " WHERE token_hash = ? RETURNING user_id, expires_at")
                .param(OpaqueTokens.hash(token))
                .query((row, number) -> new ClaimedToken(row.getObject("user_id", UUID.class),
                        row.getObject("expires_at", OffsetDateTime.class).toInstant()))
                .optional()
                .filter(claimed -> clock.instant().isBefore(claimed.expiresAt()))
                .map(ClaimedToken::userId);
    }

    void retireAllOf(UUID userId) {
        jdbc.sql("DELETE FROM " + table + " WHERE user_id = ?").param(userId).update();
    }

    private record ClaimedToken(UUID userId, Instant expiresAt) {
    }
}
