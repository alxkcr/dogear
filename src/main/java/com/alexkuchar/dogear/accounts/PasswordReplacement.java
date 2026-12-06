package com.alexkuchar.dogear.accounts;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class PasswordReplacement {

    static final String NEW_PASSWORD_FIELD = "newPassword";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokens refreshTokens;
    private final ApplicationEventPublisher events;

    PasswordReplacement(UserRepository users, PasswordEncoder passwordEncoder, RefreshTokens refreshTokens,
            ApplicationEventPublisher events) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokens = refreshTokens;
        this.events = events;
    }

    @Transactional
    void replace(User user, String newPassword) {
        WeakPasswordException.rejectIfWeak(NEW_PASSWORD_FIELD, newPassword, user.email());
        users.updatePasswordHash(user.id(), passwordEncoder.encode(newPassword));
        refreshTokens.revokeAllOf(user.id());
        events.publishEvent(new PasswordChanged(user.id()));
    }
}
