package com.alexkuchar.dogear.accounts;

record ProviderIdentity(IdentityProvider provider, String subject, String email, boolean emailVerified,
        String name, String refreshToken) {

    ProviderIdentity(IdentityProvider provider, String subject, String email, boolean emailVerified, String name) {
        this(provider, subject, email, emailVerified, name, null);
    }

    ProviderIdentity withRefreshToken(String refreshToken) {
        return new ProviderIdentity(provider, subject, email, emailVerified, name, refreshToken);
    }

    @Override
    public String toString() {
        return "ProviderIdentity[provider=" + provider + ", subject=" + subject + "]";
    }
}
