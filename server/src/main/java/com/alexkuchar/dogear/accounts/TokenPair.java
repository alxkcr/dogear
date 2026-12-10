package com.alexkuchar.dogear.accounts;

record TokenPair(AccessTokens.AccessToken accessToken, RefreshTokens.IssuedRefreshToken refreshToken) {
}
