package com.alexkuchar.dogear.accounts;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class Login {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AccessTokens accessTokens;
    private final String unknownUserHash;

    Login(UserRepository users, PasswordEncoder passwordEncoder, AccessTokens accessTokens) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.accessTokens = accessTokens;
        this.unknownUserHash = passwordEncoder.encode("unknown-user-timing-equalizer");
    }

    @Transactional(readOnly = true)
    AccessTokens.AccessToken login(String email, String password) {
        var user = users.findByEmail(Registration.normalize(email))
                .filter(candidate -> candidate.passwordHash() != null);
        var hash = user.map(User::passwordHash).orElse(unknownUserHash);
        if (!passwordEncoder.matches(password, hash) || user.isEmpty()) {
            throw new InvalidCredentialsException();
        }
        return accessTokens.issueFor(user.get());
    }
}
