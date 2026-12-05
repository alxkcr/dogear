package com.alexkuchar.dogear.accounts;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class RefreshTokens {

    static final Duration TIME_TO_LIVE = Duration.ofDays(30);

    private static final int TOKEN_BYTES = 32;

    private final RefreshTokenRepository tokens;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    RefreshTokens(RefreshTokenRepository tokens, Clock clock) {
        this.tokens = tokens;
        this.clock = clock;
    }

    @Transactional
    IssuedRefreshToken startSessionFor(User user) {
        var now = clock.instant();
        return issue(user.id(), UUID.randomUUID(), now, now.plus(TIME_TO_LIVE));
    }

    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    Rotation rotate(String presented) {
        var now = clock.instant();
        var current = tokens.findByTokenHash(hash(presented)).orElseThrow(InvalidRefreshTokenException::new);
        if (current.isRevoked()) {
            tokens.revokeFamily(current.familyId(), now);
            throw new InvalidRefreshTokenException();
        }
        if (current.isExpiredAt(now)) {
            throw new InvalidRefreshTokenException();
        }
        current.revokeAt(now);
        var successor = issue(current.userId(), current.familyId(), now, current.expiresAt());
        return new Rotation(current.userId(), successor);
    }

    @Transactional
    void revokeSession(String presented) {
        tokens.findByTokenHash(hash(presented))
                .ifPresent(token -> tokens.revokeFamily(token.familyId(), clock.instant()));
    }

    @Transactional
    void revokeAllOf(UUID userId) {
        tokens.revokeAllOf(userId, clock.instant());
    }

    private IssuedRefreshToken issue(UUID userId, UUID familyId, Instant now, Instant expiresAt) {
        var bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        var value = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.save(new RefreshToken(userId, familyId, hash(value), now, expiresAt));
        return new IssuedRefreshToken(value, Duration.between(now, expiresAt));
    }

    private static String hash(String token) {
        try {
            var digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    record IssuedRefreshToken(String value, Duration timeToLive) {

        @Override
        public String toString() {
            return "IssuedRefreshToken[value=[REDACTED], timeToLive=" + timeToLive + "]";
        }
    }

    record Rotation(UUID userId, IssuedRefreshToken refreshToken) {
    }
}
