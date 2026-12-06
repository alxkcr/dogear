package com.alexkuchar.dogear.accounts;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.http.Fault;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

@TestConfiguration(proxyBeanMethods = false)
public class GoogleIdentityProvider {

    static final String ISSUER = "https://accounts.google.com";
    static final String CLIENT_ID = "dogear-test-android.apps.googleusercontent.com";
    static final String OTHER_CLIENT_ID = "dogear-test-ios.apps.googleusercontent.com";

    private static final String JWKS_PATH = "/oauth2/v3/certs";
    private static final RSAKey SIGNING_KEY = generateKey();
    private static final WireMockServer SERVER = startServer();

    @Bean
    DynamicPropertyRegistrar googleIdentityProviderProperties() {
        return registry -> registry.add("dogear.google.jwk-set-uri", () -> SERVER.baseUrl() + JWKS_PATH);
    }

    static IdToken idToken() {
        return new IdToken();
    }

    static void serveKeys() {
        SERVER.resetAll();
        serveKeys(SERVER);
    }

    static void breakKeyEndpoint() {
        SERVER.resetAll();
        SERVER.stubFor(get(urlPathEqualTo(JWKS_PATH))
                .willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));
    }

    static RSAKey generateKey() {
        try {
            return new RSAKeyGenerator(2048).keyID(UUID.randomUUID().toString()).keyUse(KeyUse.SIGNATURE).generate();
        } catch (JOSEException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static WireMockServer startServer() {
        var server = new WireMockServer(options().dynamicPort());
        server.start();
        serveKeys(server);
        return server;
    }

    private static void serveKeys(WireMockServer server) {
        server.stubFor(get(urlPathEqualTo(JWKS_PATH)).willReturn(aResponse().withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody(new JWKSet(SIGNING_KEY.toPublicJWK()).toString())));
    }

    static final class IdToken {

        private RSAKey key = SIGNING_KEY;
        private String issuer = ISSUER;
        private String audience = CLIENT_ID;
        private String subject = UUID.randomUUID().toString().replace("-", "");
        private String email = "reader-" + UUID.randomUUID() + "@gmail.com";
        private Boolean emailVerified = true;
        private String name = "Grace Hopper";
        private Instant issuedAt = Instant.now();
        private Instant expiresAt = issuedAt.plusSeconds(3600);

        IdToken signedBy(RSAKey key) {
            this.key = key;
            return this;
        }

        IdToken issuer(String issuer) {
            this.issuer = issuer;
            return this;
        }

        IdToken audience(String audience) {
            this.audience = audience;
            return this;
        }

        IdToken subject(String subject) {
            this.subject = subject;
            return this;
        }

        IdToken email(String email) {
            this.email = email;
            return this;
        }

        IdToken emailVerified(Boolean emailVerified) {
            this.emailVerified = emailVerified;
            return this;
        }

        IdToken name(String name) {
            this.name = name;
            return this;
        }

        IdToken validBetween(Instant issuedAt, Instant expiresAt) {
            this.issuedAt = issuedAt;
            this.expiresAt = expiresAt;
            return this;
        }

        String subject() {
            return subject;
        }

        String email() {
            return email;
        }

        String sign() {
            var claims = new JWTClaimsSet.Builder()
                    .issuer(issuer)
                    .audience(audience)
                    .subject(subject)
                    .claim("email", email)
                    .claim("email_verified", emailVerified)
                    .claim("name", name)
                    .issueTime(Date.from(issuedAt))
                    .expirationTime(Date.from(expiresAt))
                    .build();
            var header = new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(SIGNING_KEY.getKeyID()).build();
            var jwt = new SignedJWT(header, claims);
            try {
                jwt.sign(new RSASSASigner(key));
            } catch (JOSEException exception) {
                throw new IllegalStateException(exception);
            }
            return jwt.serialize();
        }
    }
}
