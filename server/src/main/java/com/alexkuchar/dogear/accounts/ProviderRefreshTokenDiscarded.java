package com.alexkuchar.dogear.accounts;

record ProviderRefreshTokenDiscarded(IdentityProvider provider, String refreshToken) {

    @Override
    public String toString() {
        return "ProviderRefreshTokenDiscarded[provider=" + provider + ", refreshToken=[REDACTED]]";
    }
}
