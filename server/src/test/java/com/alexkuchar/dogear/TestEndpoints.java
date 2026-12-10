package com.alexkuchar.dogear;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.annotation.Order;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@TestConfiguration(proxyBeanMethods = false)
@RestController
@Hidden
public class TestEndpoints {

    @Bean
    @Order(0)
    SecurityFilterChain testEndpointSecurity(HttpSecurity http) {
        return http
                .securityMatcher("/test/**")
                .authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                .build();
    }

    @GetMapping("/test/failing")
    String fail() {
        throw new IllegalStateException("secret internal detail");
    }

    @GetMapping("/api/v1/admin/test/ping")
    String adminPing() {
        return "pong";
    }

    @GetMapping("/api/v1/test/me")
    String me(@AuthenticationPrincipal Jwt jwt) {
        return jwt.getSubject();
    }

    @GetMapping("/api/v1/test/access-denied")
    String denyAccess() {
        throw new AccessDeniedException("secret internal detail");
    }

    @GetMapping("/api/v1/test/authentication-failure")
    String failAuthentication() {
        throw new BadCredentialsException("secret internal detail");
    }

    @GetMapping("/test/thread")
    String isVirtual() {
        return String.valueOf(Thread.currentThread().isVirtual());
    }
}
