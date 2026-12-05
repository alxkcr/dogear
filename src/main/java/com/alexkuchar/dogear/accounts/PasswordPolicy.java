package com.alexkuchar.dogear.accounts;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

final class PasswordPolicy {

    static final int MIN_CHARACTERS = 12;
    static final int MAX_BYTES = 72;

    private PasswordPolicy() {
    }

    static Optional<String> violation(String password) {
        if (password == null || password.codePointCount(0, password.length()) < MIN_CHARACTERS) {
            return Optional.of("must be at least " + MIN_CHARACTERS + " characters long");
        }
        if (password.isBlank()) {
            return Optional.of("must not consist of only whitespace");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            return Optional.of("must be at most " + MAX_BYTES + " bytes long");
        }
        return Optional.empty();
    }
}
