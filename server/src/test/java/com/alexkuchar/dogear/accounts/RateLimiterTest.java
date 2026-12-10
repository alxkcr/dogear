package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.MutableClock;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class RateLimiterTest {

    private static final RateLimit THREE_PER_MINUTE = new RateLimit("test", 3, Duration.ofMinutes(1));

    private final MutableClock clock = new MutableClock();
    private final RateLimiter limiter = new RateLimiter(clock);

    @Test
    void allowsAttemptsUpToTheLimit() {
        assertThatCode(() -> acquireTimes(3, "1.2.3.4")).doesNotThrowAnyException();
    }

    @Test
    void rejectsTheAttemptAfterTheLimitWithTimeUntilTheWindowEnds() {
        acquireTimes(3, "1.2.3.4");
        clock.advance(Duration.ofSeconds(20));

        var rejection = catchThrowableOfType(TooManyRequestsException.class,
                () -> limiter.acquire(THREE_PER_MINUTE, "1.2.3.4"));

        assertThat(rejection.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(rejection.retryAfter()).isEqualTo(Duration.ofSeconds(40));
        assertThat(rejection.getHeaders().getFirst("Retry-After")).isEqualTo("40");
    }

    @Test
    void allowsAttemptsAgainOnceTheWindowHasPassed() {
        acquireTimes(3, "1.2.3.4");

        clock.advance(Duration.ofMinutes(1));

        assertThatCode(() -> acquireTimes(3, "1.2.3.4")).doesNotThrowAnyException();
    }

    @Test
    void countsEachKeySeparately() {
        acquireTimes(3, "1.2.3.4");

        assertThatCode(() -> limiter.acquire(THREE_PER_MINUTE, "5.6.7.8")).doesNotThrowAnyException();
    }

    @Test
    void countsEachLimitSeparatelyForTheSameKey() {
        acquireTimes(3, "1.2.3.4");

        assertThatCode(() -> limiter.acquire(new RateLimit("other", 1, Duration.ofMinutes(1)), "1.2.3.4"))
                .doesNotThrowAnyException();
    }

    @Test
    void retryAfterIsRoundedUpToWholeSeconds() {
        acquireTimes(3, "1.2.3.4");
        clock.advance(Duration.ofMillis(59_500));

        var rejection = catchThrowableOfType(TooManyRequestsException.class,
                () -> limiter.acquire(THREE_PER_MINUTE, "1.2.3.4"));

        assertThat(rejection.getHeaders().getFirst("Retry-After")).isEqualTo("1");
    }

    private void acquireTimes(int times, String key) {
        for (var i = 0; i < times; i++) {
            limiter.acquire(THREE_PER_MINUTE, key);
        }
    }
}
