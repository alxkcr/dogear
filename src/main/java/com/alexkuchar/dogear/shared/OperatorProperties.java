package com.alexkuchar.dogear.shared;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("dogear.operator")
record OperatorProperties(
        @NotBlank String name,
        @NotBlank String street,
        @NotBlank String postalCode,
        @NotBlank String city,
        @NotBlank String country,
        @NotBlank @Email String email,
        String phone) {
}
