package com.alexkuchar.dogear.accounts;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.core.io.ClassPathResource;

final class PasswordPolicy {

    static final int MIN_CHARACTERS = 12;
    static final int MAX_BYTES = 72;

    private static final String SERVICE_NAME = "dogear";
    private static final int MIN_CONTEXT_WORD_LENGTH = 3;
    private static final Set<String> COMMON_PASSWORDS = load("accounts/common-passwords.txt");

    private PasswordPolicy() {
    }

    static Optional<String> violation(String password, String email) {
        if (password == null || password.codePointCount(0, password.length()) < MIN_CHARACTERS) {
            return Optional.of("must be at least " + MIN_CHARACTERS + " characters long");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            return Optional.of("must be at most " + MAX_BYTES + " bytes long");
        }
        if (password.codePoints().distinct().count() == 1) {
            return Optional.of("must not repeat a single character");
        }
        var lowerCase = password.toLowerCase(Locale.ROOT);
        if (COMMON_PASSWORDS.contains(lowerCase)) {
            return Optional.of("is too common");
        }
        if (containsContextWord(lowerCase, email)) {
            return Optional.of("must not contain the email address or the service name");
        }
        return Optional.empty();
    }

    private static boolean containsContextWord(String lowerCasePassword, String email) {
        if (lowerCasePassword.contains(SERVICE_NAME)) {
            return true;
        }
        if (email == null) {
            return false;
        }
        var at = email.indexOf('@');
        var localPart = (at < 0 ? email : email.substring(0, at)).strip().toLowerCase(Locale.ROOT);
        return localPart.length() >= MIN_CONTEXT_WORD_LENGTH && lowerCasePassword.contains(localPart);
    }

    private static Set<String> load(String resource) {
        try (var reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource(resource).getInputStream(), StandardCharsets.UTF_8))) {
            return reader.lines()
                    .map(line -> line.toLowerCase(Locale.ROOT))
                    .filter(line -> line.codePointCount(0, line.length()) >= MIN_CHARACTERS)
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
