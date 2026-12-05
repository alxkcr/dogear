package com.alexkuchar.dogear.accounts;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class Passwords {

    static final String NEW_PASSWORD_FIELD = "newPassword";

    private final JdbcClient jdbc;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokens refreshTokens;
    private final ApplicationEventPublisher events;

    Passwords(JdbcClient jdbc, UserRepository users, PasswordEncoder passwordEncoder, RefreshTokens refreshTokens,
            ApplicationEventPublisher events) {
        this.jdbc = jdbc;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokens = refreshTokens;
        this.events = events;
    }

    @Transactional
    void replace(User user, String newPassword) {
        WeakPasswordException.rejectIfWeak(NEW_PASSWORD_FIELD, newPassword, user.email());
        users.updatePasswordHash(user.id(), passwordEncoder.encode(newPassword));
        jdbc.sql("DELETE FROM password_reset_tokens WHERE user_id = ?").param(user.id()).update();
        refreshTokens.revokeAllOf(user.id());
        events.publishEvent(new PasswordChanged(user.id()));
    }
}
