package com.alexkuchar.dogear.accounts;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("dogear.admin")
record AdminProperties(String email, String password, @DefaultValue("Admin") String displayName) {

    boolean isConfigured() {
        return email != null && !email.isBlank();
    }
}
