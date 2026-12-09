package com.alexkuchar.dogear.accounts;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("dogear.jwt")
record JwtProperties(@NotBlank String privateKey, @NotBlank String publicKey) {

    @Override
    public String toString() {
        return "JwtProperties[privateKey=[REDACTED], publicKey=" + publicKey + "]";
    }
}
