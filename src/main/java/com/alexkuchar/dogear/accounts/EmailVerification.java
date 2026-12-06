package com.alexkuchar.dogear.accounts;

import java.time.Clock;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class EmailVerification {

    private final OneTimeLinkTokens tokens;
    private final UserRepository users;
    private final ApplicationEventPublisher events;

    EmailVerification(JdbcClient jdbc, UserRepository users, ApplicationEventPublisher events, Clock clock) {
        this.tokens = new OneTimeLinkTokens("email_verification_tokens", jdbc, clock);
        this.users = users;
        this.events = events;
    }

    @Transactional
    String issueToken(UUID userId) {
        return tokens.issue(userId);
    }

    @Transactional
    void verify(String token) {
        users.markEmailVerified(tokens.claim(token).orElseThrow(InvalidVerificationLinkException::new));
    }

    @Transactional
    void requestNewEmail(String email) {
        users.findByEmail(Registration.normalize(email))
                .filter(user -> !user.emailVerified())
                .ifPresent(user -> events.publishEvent(new VerificationEmailRequested(user.id())));
    }
}
