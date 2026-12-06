package com.alexkuchar.dogear.accounts;

import java.time.Clock;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PasswordReset {

    private final OneTimeLinkTokens tokens;
    private final UserRepository users;
    private final PasswordReplacement passwordReplacement;
    private final ApplicationEventPublisher events;

    PasswordReset(JdbcClient jdbc, UserRepository users, PasswordReplacement passwordReplacement,
            ApplicationEventPublisher events, Clock clock) {
        this.tokens = new OneTimeLinkTokens("password_reset_tokens", jdbc, clock);
        this.users = users;
        this.passwordReplacement = passwordReplacement;
        this.events = events;
    }

    @Transactional
    void request(String email) {
        users.findByEmail(Registration.normalize(email))
                .ifPresent(user -> events.publishEvent(new PasswordResetRequested(user.id())));
    }

    @Transactional
    String issueToken(UUID userId) {
        return tokens.issue(userId);
    }

    @Transactional
    void confirm(String token, String newPassword) {
        var user = tokens.claim(token).flatMap(users::findById).orElseThrow(InvalidResetLinkException::new);
        passwordReplacement.replace(user, newPassword);
    }

    @Transactional
    void retireLinksOf(UUID userId) {
        tokens.retireAllOf(userId);
    }
}
