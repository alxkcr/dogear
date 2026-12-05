package com.alexkuchar.dogear.accounts;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
@EnableConfigurationProperties(AccountMailProperties.class)
class PasswordResetMailer {

    static final String RESET_PASSWORD_PATH = "/reset-password";

    private final UserRepository users;
    private final PasswordReset passwordReset;
    private final MailSender mailSender;
    private final AccountMailProperties properties;

    PasswordResetMailer(UserRepository users, PasswordReset passwordReset, MailSender mailSender,
            AccountMailProperties properties) {
        this.users = users;
        this.passwordReset = passwordReset;
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @ApplicationModuleListener
    void on(PasswordResetRequested event) {
        users.findById(event.userId())
                .ifPresent(user -> mailSender.send(resetMessage(user.email(), passwordReset.issueToken(user.id()))));
    }

    private SimpleMailMessage resetMessage(String to, String token) {
        var link = UriComponentsBuilder.fromUri(properties.linkBaseUrl())
                .path(RESET_PASSWORD_PATH)
                .queryParam("token", token)
                .build()
                .toUriString();
        var message = new SimpleMailMessage();
        message.setFrom(properties.from());
        message.setTo(to);
        message.setSubject("Reset your Dogear password");
        message.setText("""
                Hi,

                someone asked to reset the password of your Dogear account. To choose a new password, open this \
                link within 24 hours:

                %s

                The link works once. If you did not ask for a password reset, you can ignore this email; your \
                password stays the same.
                """.formatted(link));
        return message;
    }
}
