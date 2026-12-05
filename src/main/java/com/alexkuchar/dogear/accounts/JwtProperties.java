package com.alexkuchar.dogear.accounts;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("dogear.jwt")
record JwtProperties(@NotBlank @Size(min = 32) String secret) {
}
