package com.alexkuchar.dogear.covers;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("dogear.covers")
record CoversProperties(
        @NotNull URI publicBaseUrl,
        @DefaultValue("https://covers.openlibrary.org") @NotNull URI sourceBaseUrl,
        @DefaultValue("dogear/1.0 (dogear@alexkuchar.com)") @NotBlank String userAgent,
        @DefaultValue("1s") @NotNull Duration fetchInterval,
        @DefaultValue("5s") @NotNull Duration connectTimeout,
        @DefaultValue("30s") @NotNull Duration readTimeout,
        @Valid @NotNull Storage storage) {

    String publicUrl(String key) {
        var base = publicBaseUrl.toString();
        return (base.endsWith("/") ? base : base + "/") + key;
    }

    record Storage(
            @NotNull URI endpoint,
            @DefaultValue("auto") @NotBlank String region,
            @NotBlank String bucket,
            @NotBlank String accessKey,
            @NotBlank String secretKey,
            @DefaultValue("true") boolean pathStyle,
            @DefaultValue("false") boolean initializeBucket) {
    }
}
