package com.alexkuchar.dogear.accounts;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
@EnableConfigurationProperties(AccountMailProperties.class)
class PasswordMailer {

    static final String WEBSITE_RESET_PASSWORD_PATH = "/reset-password";

    private final UserRepository users;
    private final PasswordReset passwordReset;
    private final MailSender mailSender;
    private final AccountMailProperties properties;

    PasswordMailer(UserRepository users, PasswordReset passwordReset, MailSender mailSender,
            AccountMailProperties properties) {
        this.users = users;
        this.passwordReset = passwordReset;
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @ApplicationModuleListener
    void on(PasswordResetRequested event) {
        users.findById(event.userId())
                .filter(User::emailDeliverable)
                .ifPresent(user -> mailSender.send(resetMessage(user.email(), passwordReset.issueToken(user.id()))));
    }

    @ApplicationModuleListener
    void on(PasswordChanged event) {
        users.findById(event.userId())
                .filter(User::emailDeliverable)
                .ifPresent(user -> mailSender.send(changeNotice(user.email())));
    }

    private SimpleMailMessage changeNotice(String to) {
        var message = new SimpleMailMessage();
        message.setFrom(properties.from());
        message.setTo(to);
        message.setSubject("Your Dogear password was changed");
        message.setText("""
                Hi,

                the password of your Dogear account was just changed, and all devices were signed out.

                If this was not you, reset your password right away with the "Forgot password" option in the app.
                """);
        return message;
    }

    private SimpleMailMessage resetMessage(String to, String token) {
        var link = UriComponentsBuilder.fromUri(properties.linkBaseUrl())
                .path(WEBSITE_RESET_PASSWORD_PATH)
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
                link within 24 hours on the device where the Dogear app is installed:

                %s

                The link works once. If you did not ask for a password reset, you can ignore this email; your \
                password stays the same.
                """.formatted(link));
        return message;
    }
}
