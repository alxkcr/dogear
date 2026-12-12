package com.alexkuchar.dogear.accounts;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration(proxyBeanMethods = false)
class SecurityConfiguration {

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, JwtAuthenticationConverter jwtAuthenticationConverter,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {
        var entryPoint = problemEntryPoint(exceptionResolver);
        var accessDeniedHandler = problemAccessDeniedHandler(exceptionResolver);
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login",
                                "/api/v1/auth/refresh", "/api/v1/auth/logout",
                                AuthController.BASE_PATH + AuthController.RESEND_VERIFICATION_PATH,
                                AuthController.BASE_PATH + AuthController.PASSWORD_RESET_PATH,
                                AuthController.BASE_PATH + AuthController.CONFIRM_PASSWORD_RESET_PATH,
                                AuthController.BASE_PATH + SocialLoginController.GOOGLE_PATH,
                                AuthController.BASE_PATH + SocialLoginController.APPLE_PATH,
                                AuthController.BASE_PATH + AppleNotificationController.NOTIFICATIONS_PATH).permitAll()
                        .requestMatchers(HttpMethod.GET, AuthController.BASE_PATH + AuthController.VERIFY_EMAIL_PATH)
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/books/search", "/api/v1/books/search/open-library",
                                "/api/v1/books/{id}",
                                "/api/v1/books/isbn/{isbn}", "/api/v1/books/open-library/works/{workId}",
                                "/api/v1/books/{bookId}/editions", "/api/v1/books/{bookId}/reviews",
                                "/api/v1/authors/{id}", "/api/v1/authors/{id}/books",
                                "/api/v1/genres", "/api/v1/genres/{genre}/books").permitAll()
                        .requestMatchers("/actuator/health/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/error").permitAll()
                        .requestMatchers("/api/v1/admin/**").hasRole(Role.ADMIN.name())
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private static AuthenticationEntryPoint problemEntryPoint(HandlerExceptionResolver exceptionResolver) {
        var bearer = new BearerTokenAuthenticationEntryPoint();
        return (request, response, exception) -> {
            bearer.commence(request, response, exception);
            exceptionResolver.resolveException(request, response, null, exception);
        };
    }

    private static AccessDeniedHandler problemAccessDeniedHandler(HandlerExceptionResolver exceptionResolver) {
        var bearer = new BearerTokenAccessDeniedHandler();
        return (request, response, exception) -> {
            bearer.handle(request, response, exception);
            exceptionResolver.resolveException(request, response, null, exception);
        };
    }
}
