package com.alexkuchar.dogear.accounts;

import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PasswordChange {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Passwords passwords;

    PasswordChange(UserRepository users, PasswordEncoder passwordEncoder, Passwords passwords) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.passwords = passwords;
    }

    @Transactional
    void change(UUID userId, String currentPassword, String newPassword) {
        var user = users.findById(userId)
                .filter(candidate -> candidate.passwordHash() != null)
                .filter(candidate -> passwordEncoder.matches(currentPassword, candidate.passwordHash()))
                .orElseThrow(WrongCurrentPasswordException::new);
        passwords.replace(user, newPassword);
    }
}
