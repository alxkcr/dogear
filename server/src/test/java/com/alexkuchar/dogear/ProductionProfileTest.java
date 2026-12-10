package com.alexkuchar.dogear;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;

class ProductionProfileTest {

    private final StandardEnvironment production = production();

    @Test
    void sendsAccountMailFromTheProductDomain() {
        assertThat(production.getProperty("dogear.mail.from")).isEqualTo("noreply@usedogear.com");
    }

    @Test
    void linksAccountMailToTheWebsite() {
        assertThat(production.getProperty("dogear.mail.link-base-url")).isEqualTo("https://usedogear.com");
    }

    @Test
    void servesCoversFromTheCoversHost() {
        assertThat(production.getProperty("dogear.covers.public-base-url")).isEqualTo("https://covers.usedogear.com");
    }

    private static StandardEnvironment production() {
        var environment = new StandardEnvironment();
        var sources = environment.getPropertySources();
        sources.addFirst(load("application.yaml"));
        sources.addFirst(load("application-prod.yaml"));
        return environment;
    }

    private static PropertySource<?> load(String name) {
        try {
            return new YamlPropertySourceLoader().load(name, new ClassPathResource(name)).getFirst();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
