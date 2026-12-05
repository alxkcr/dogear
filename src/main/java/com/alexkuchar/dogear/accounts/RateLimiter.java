package com.alexkuchar.dogear.accounts;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Component;

@Component
class RateLimiter {

    private static final Duration SWEEP_INTERVAL = Duration.ofMinutes(1);

    private final Clock clock;
    private final ConcurrentMap<Bucket, Window> windows = new ConcurrentHashMap<>();
    private volatile Instant nextSweep = Instant.MIN;

    RateLimiter(Clock clock) {
        this.clock = clock;
    }

    void acquire(RateLimit limit, String key) {
        var now = clock.instant();
        sweepExpiredWindows(now);
        var window = windows.compute(new Bucket(limit.name(), key), (bucket, current) ->
                current == null || current.hasEndedAt(now)
                        ? new Window(now.plus(limit.window()), 1)
                        : current.withAnotherAttempt());
        if (window.attempts() > limit.attempts()) {
            throw new TooManyRequestsException(roundedUpToSeconds(Duration.between(now, window.end())));
        }
    }

    private void sweepExpiredWindows(Instant now) {
        if (now.isBefore(nextSweep)) {
            return;
        }
        nextSweep = now.plus(SWEEP_INTERVAL);
        windows.values().removeIf(window -> window.hasEndedAt(now));
    }

    private static Duration roundedUpToSeconds(Duration duration) {
        var seconds = duration.toSeconds() + (duration.toNanosPart() > 0 ? 1 : 0);
        return Duration.ofSeconds(Math.max(1, seconds));
    }

    private record Bucket(String limit, String key) {
    }

    private record Window(Instant end, int attempts) {

        boolean hasEndedAt(Instant now) {
            return !now.isBefore(end);
        }

        Window withAnotherAttempt() {
            return new Window(end, attempts == Integer.MAX_VALUE ? attempts : attempts + 1);
        }
    }
}
