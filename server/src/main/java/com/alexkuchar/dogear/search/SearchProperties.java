package com.alexkuchar.dogear.search;

import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("dogear.search")
record SearchProperties(@DefaultValue("1s") @NotNull Duration timeout) {
}
