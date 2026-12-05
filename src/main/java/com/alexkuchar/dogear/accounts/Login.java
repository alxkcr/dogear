package com.alexkuchar.dogear.accounts;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class Login {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Sessions sessions;
    private final String unknownUserHash;

    Login(UserRepository users, PasswordEncoder passwordEncoder, Sessions sessions) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.sessions = sessions;
        this.unknownUserHash = passwordEncoder.encode("unknown-user-timing-equalizer");
    }

    @Transactional
    TokenPair login(String email, String password) {
        var user = users.findByEmail(Registration.normalize(email))
                .filter(candidate -> candidate.passwordHash() != null);
        var hash = user.map(User::passwordHash).orElse(unknownUserHash);
        if (!passwordEncoder.matches(password, hash) || user.isEmpty()) {
            throw new InvalidCredentialsException();
        }
        return sessions.start(user.get());
    }
}
