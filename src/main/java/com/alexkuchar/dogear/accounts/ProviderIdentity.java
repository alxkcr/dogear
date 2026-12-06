package com.alexkuchar.dogear.accounts;

record ProviderIdentity(IdentityProvider provider, String subject, String email, boolean emailVerified,
        String name) {
}
