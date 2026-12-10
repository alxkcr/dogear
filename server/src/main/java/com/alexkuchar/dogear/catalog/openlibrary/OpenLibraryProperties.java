package com.alexkuchar.dogear.catalog.openlibrary;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("dogear.open-library")
record OpenLibraryProperties(
        @DefaultValue("https://openlibrary.org") @NotNull URI baseUrl,
        @DefaultValue("dogear/1.0 (dogear@alexkuchar.com)") @NotBlank String userAgent,
        @DefaultValue("2s") @NotNull Duration connectTimeout,
        @DefaultValue("5s") @NotNull Duration readTimeout,
        @DefaultValue CircuitBreaker circuitBreaker) {

    record CircuitBreaker(
            @DefaultValue("10") @Min(1) int slidingWindowSize,
            @DefaultValue("5") @Min(1) int minimumNumberOfCalls,
            @DefaultValue("50") @Min(1) @Max(100) float failureRateThreshold,
            @DefaultValue("30s") @NotNull Duration waitDurationInOpenState) {
    }
}
