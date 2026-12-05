package com.alexkuchar.dogear.accounts;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("dogear.admin")
record AdminProperties(
        @Email @Size(max = 254) String email,
        String password,
        @DefaultValue("Admin") @NotBlank @Size(max = 50) String displayName) {

    @Override
    public String toString() {
        return "AdminProperties[email=" + email + ", password=[REDACTED], displayName=" + displayName + "]";
    }

    boolean isConfigured() {
        return email != null && !email.isBlank();
    }
}
