package com.alexkuchar.dogear.accounts;

import java.time.Clock;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    @Transactional
    User register(String email, String password, String displayName, Role role) {
        var normalizedEmail = normalize(email);
        if (users.existsByEmail(normalizedEmail)) {
            throw new RegistrationConflictException();
        }
        var user = new User(normalizedEmail, displayName.strip(), passwordEncoder.encode(password), role, clock.instant());
        try {
            return users.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            throw new RegistrationConflictException();
        }
    }

    static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
