package com.alexkuchar.dogear.accounts;

import java.util.UUID;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
@EnableConfigurationProperties(AccountMailProperties.class)
class VerificationMailer {

    static final String WEBSITE_VERIFY_EMAIL_PATH = "/verify-email";

    private final UserRepository users;
    private final EmailVerification verification;
    private final MailSender mailSender;
    private final AccountMailProperties properties;

    VerificationMailer(UserRepository users, EmailVerification verification, MailSender mailSender,
            AccountMailProperties properties) {
        this.users = users;
        this.verification = verification;
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @ApplicationModuleListener
    void on(UserRegistered event) {
        send(event.userId());
    }

    @ApplicationModuleListener
    void on(VerificationEmailRequested event) {
        send(event.userId());
    }

    private void send(UUID userId) {
        users.findById(userId)
                .filter(user -> !user.emailVerified() && user.emailDeliverable())
                .ifPresent(user -> mailSender.send(message(user.email(), verification.issueToken(user.id()))));
    }

    private SimpleMailMessage message(String to, String token) {
        var link = UriComponentsBuilder.fromUri(properties.linkBaseUrl())
                .path(WEBSITE_VERIFY_EMAIL_PATH)
                .queryParam("token", token)
                .build()
                .toUriString();
        var message = new SimpleMailMessage();
        message.setFrom(properties.from());
        message.setTo(to);
        message.setSubject("Confirm your email address for Dogear");
        message.setText("""
                Hi,

                please confirm your email address for Dogear by opening this link within 24 hours:

                %s

                If you did not create a Dogear account, you can ignore this email.
                """.formatted(link));
        return message;
    }
}
