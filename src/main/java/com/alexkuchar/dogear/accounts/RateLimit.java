package com.alexkuchar.dogear.accounts;

import java.time.Duration;
import java.util.Objects;

record RateLimit(String name, int attempts, Duration window) {

    RateLimit {
        Objects.requireNonNull(name);
        if (attempts < 1 || window.isNegative() || window.isZero()) {
            throw new IllegalArgumentException("A rate limit needs at least one attempt and a positive window");
        }
    }
}
