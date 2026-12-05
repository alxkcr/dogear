package com.alexkuchar.dogear.catalog.importing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("dogear.catalog.import")
record CatalogImportProperties(
        @DefaultValue("https://openlibrary.org/data/") URI dumpBaseUrl,
        @DefaultValue("20000") @Positive int topWorks,
        @DefaultValue("dogear/1.0 (dogear@alexkuchar.com)") @NotBlank String userAgent,
        @DefaultValue("30s") Duration connectTimeout) {

    URI dumpUrl(String fileName) {
        var base = dumpBaseUrl.toString();
        return URI.create(base.endsWith("/") ? base + fileName : base + "/" + fileName);
    }
}
