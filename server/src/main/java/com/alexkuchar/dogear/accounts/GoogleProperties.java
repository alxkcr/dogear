package com.alexkuchar.dogear.accounts;

import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("dogear.google")
record GoogleProperties(
        @DefaultValue List<String> clientIds,
        @NotNull @DefaultValue("https://www.googleapis.com/oauth2/v3/certs") URI jwkSetUri) {
}
