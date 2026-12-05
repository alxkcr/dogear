package com.alexkuchar.dogear.accounts;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class Sessions {

    private final UserRepository users;
    private final AccessTokens accessTokens;
    private final RefreshTokens refreshTokens;

    Sessions(UserRepository users, AccessTokens accessTokens, RefreshTokens refreshTokens) {
        this.users = users;
        this.accessTokens = accessTokens;
        this.refreshTokens = refreshTokens;
    }

    @Transactional
    TokenPair start(User user) {
        return new TokenPair(accessTokens.issueFor(user), refreshTokens.startSessionFor(user));
    }

    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    TokenPair refresh(String refreshToken) {
        var rotation = refreshTokens.rotate(refreshToken);
        var user = users.findById(rotation.userId()).orElseThrow(InvalidRefreshTokenException::new);
        return new TokenPair(accessTokens.issueFor(user), rotation.refreshToken());
    }

    @Transactional
    void end(String refreshToken) {
        refreshTokens.revokeSession(refreshToken);
    }
}
