package com.alexkuchar.dogear.shared;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class ApiDocumentationConfiguration {

    private static final String BEARER_AUTH = "bearerAuth";

    @Bean
    OpenAPI dogearOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Dogear API")
                        .description("""
                                Open-source book tracking, discovery and review API.

                                In production it is served at `https://api.usedogear.com/api/v1`.

                                Book data and cover images come from [Open Library](https://openlibrary.org). \
                                Each Book carries its `openLibraryKey`, so clients can link back to its Open Library page.""")
                        .version("v1")
                        .license(new License().name("Apache-2.0").url("https://www.apache.org/licenses/LICENSE-2.0")))
                .components(new Components().addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH));
    }
}
