package com.alexkuchar.dogear.accounts;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.ErrorResponseException;

@Service
class PasswordChange {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final PasswordReplacement passwordReplacement;
    private final PasswordReset passwordReset;

    PasswordChange(UserRepository users, PasswordEncoder passwordEncoder, PasswordReplacement passwordReplacement,
            PasswordReset passwordReset) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.passwordReplacement = passwordReplacement;
        this.passwordReset = passwordReset;
    }

    @Transactional
    void change(UUID userId, String currentPassword, String newPassword) {
        var user = users.findById(userId)
                .filter(candidate -> candidate.passwordHash() != null)
                .filter(candidate -> passwordEncoder.matches(currentPassword, candidate.passwordHash()))
                .orElseThrow(() -> new ErrorResponseException(HttpStatus.FORBIDDEN));
        passwordReplacement.replace(user, newPassword);
        passwordReset.retireLinksOf(user.id());
    }
}
