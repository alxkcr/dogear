package com.alexkuchar.dogear.accounts;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("dogear.apple")
record AppleProperties(
        @NotBlank @DefaultValue("com.alexkuchar.dogear") String clientId,
        String teamId,
        String keyId,
        String privateKey,
        @NotNull @DefaultValue("https://appleid.apple.com/auth/keys") URI jwkSetUri,
        @NotNull @DefaultValue("https://appleid.apple.com/auth/token") URI tokenUri,
        @NotNull @DefaultValue("https://appleid.apple.com/auth/revoke") URI revokeUri) {

    boolean hasKey() {
        return hasText(teamId) && hasText(keyId) && hasText(privateKey);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
