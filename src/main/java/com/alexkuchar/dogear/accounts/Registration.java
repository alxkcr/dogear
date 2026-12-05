package com.alexkuchar.dogear.accounts;

import java.time.Clock;
import java.util.Locale;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
class Registration {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    Registration(UserRepository users, PasswordEncoder passwordEncoder, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    void register(String email, String password, String displayName, Role role) {
        users.insertUnlessEmailTaken(UUID.randomUUID(), normalize(email), displayName.strip(),
                passwordEncoder.encode(password), role.name(), clock.instant());
    }

    static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
