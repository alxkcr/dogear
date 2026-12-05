package com.alexkuchar.dogear.accounts;

import java.time.Clock;
import java.util.Locale;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class Registration {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    Registration(UserRepository users, PasswordEncoder passwordEncoder, ApplicationEventPublisher events, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    void register(String email, String password, String displayName, Role role) {
        var id = UUID.randomUUID();
        var inserted = users.insertUnlessEmailTaken(id, normalize(email), displayName.strip(),
                passwordEncoder.encode(password), role.name(), clock.instant());
        if (inserted == 1) {
            events.publishEvent(new UserRegistered(id));
        }
    }

    static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
