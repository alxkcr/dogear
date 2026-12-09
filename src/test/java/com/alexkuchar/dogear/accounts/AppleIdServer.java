package com.alexkuchar.dogear.accounts;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import com.nimbusds.jose.util.JSONObjectUtils;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

@TestConfiguration(proxyBeanMethods = false)
public class AppleIdServer {

    static final String ISSUER = "https://appleid.apple.com";
    static final String CLIENT_ID = "com.alexkuchar.dogear";
    static final String TEAM_ID = "TEAM123456";
    static final String KEY_ID = "KEY1234567";

    private static final String JWKS_PATH = "/auth/keys";
    private static final String TOKEN_PATH = "/auth/token";
    private static final String REVOKE_PATH = "/auth/revoke";
    private static final RSAKey SIGNING_KEY = GoogleJwksServer.generateKey();
    private static final ECKey CLIENT_KEY = generateClientKey();
    private static final WireMockServer SERVER = startServer();

    @Bean
    DynamicPropertyRegistrar appleIdentityProviderProperties() {
        return registry -> {
            registry.add("dogear.apple.jwk-set-uri", () -> SERVER.baseUrl() + JWKS_PATH);
            registry.add("dogear.apple.token-uri", () -> SERVER.baseUrl() + TOKEN_PATH);
            registry.add("dogear.apple.revoke-uri", () -> SERVER.baseUrl() + REVOKE_PATH);
            registry.add("dogear.apple.team-id", () -> TEAM_ID);
            registry.add("dogear.apple.key-id", () -> KEY_ID);
            registry.add("dogear.apple.private-key", AppleIdServer::clientPrivateKeyPem);
        };
    }

    static IdToken idToken() {
        return new IdToken();
    }

    static void reset() {
        SERVER.resetAll();
        stubDefaults(SERVER);
    }

    static Grant grantFor(IdToken token) {
        var code = "code-" + UUID.randomUUID();
        var refreshToken = "apple-refresh-" + UUID.randomUUID();
        SERVER.stubFor(post(urlPathEqualTo(TOKEN_PATH))
                .withRequestBody(containing("code=" + code))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"access_token":"apple-access","token_type":"Bearer","expires_in":3600,\
                                "refresh_token":"%s","id_token":"%s"}""".formatted(refreshToken, token.sign()))));
        return new Grant(code, refreshToken);
    }

    static void failTokenRequests(int status, String error) {
        SERVER.stubFor(post(urlPathEqualTo(TOKEN_PATH)).atPriority(1)
                .willReturn(aResponse().withStatus(status)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"%s\"}".formatted(error))));
    }

    static List<String> revokedTokens() {
        return revocationRequests().stream().map(revocation -> revocation.get("token")).toList();
    }

    static Map<String, String> lastTokenRequest() {
        return formOf(SERVER.findAll(postRequestedFor(urlPathEqualTo(TOKEN_PATH))).getLast().getBodyAsString());
    }

    static int tokenRequestCount() {
        return SERVER.findAll(postRequestedFor(urlPathEqualTo(TOKEN_PATH))).size();
    }

    static List<Map<String, String>> revocationRequests() {
        return SERVER.findAll(postRequestedFor(urlPathEqualTo(REVOKE_PATH))).stream()
                .map(request -> formOf(request.getBodyAsString()))
                .toList();
    }

    private static Map<String, String> formOf(String body) {
        return Arrays.stream(body.split("&"))
                .map(pair -> pair.split("=", 2))
                .collect(Collectors.toMap(pair -> decode(pair[0]), pair -> decode(pair[1])));
    }

    static ECKey clientPublicKey() {
        return CLIENT_KEY.toPublicJWK();
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private static ECKey generateClientKey() {
        try {
            return new ECKeyGenerator(Curve.P_256).keyID(KEY_ID).generate();
        } catch (JOSEException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static String clientPrivateKeyPem() {
        try {
            var encoded = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                    .encodeToString(CLIENT_KEY.toPrivateKey().getEncoded());
            return "-----BEGIN PRIVATE KEY-----\n" + encoded + "\n-----END PRIVATE KEY-----\n";
        } catch (JOSEException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static WireMockServer startServer() {
        var server = new WireMockServer(options().dynamicPort());
        server.start();
        stubDefaults(server);
        return server;
    }

    private static void stubDefaults(WireMockServer server) {
        server.stubFor(get(urlPathEqualTo(JWKS_PATH)).willReturn(aResponse().withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody(new JWKSet(SIGNING_KEY.toPublicJWK()).toString())));
        server.stubFor(post(urlPathEqualTo(REVOKE_PATH)).willReturn(aResponse().withStatus(200)));
        server.stubFor(post(urlPathEqualTo(TOKEN_PATH)).atPriority(10).willReturn(aResponse().withStatus(400)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"error\":\"invalid_grant\"}")));
    }

    static Notification notification(String type, String subject) {
        return new Notification(type, subject);
    }

    record Grant(String code, String refreshToken) {
    }

    static final class Notification {

        private final Map<String, Object> events = new LinkedHashMap<>();
        private RSAKey key = SIGNING_KEY;
        private String audience = CLIENT_ID;
        private boolean eventsAsString = true;

        private Notification(String type, String subject) {
            events.put("type", type);
            events.put("sub", subject);
            events.put("event_time", Instant.now().toEpochMilli());
        }

        Notification email(String email) {
            events.put("email", email);
            events.put("is_private_email", "true");
            return this;
        }

        Notification signedBy(RSAKey key) {
            this.key = key;
            return this;
        }

        Notification audience(String audience) {
            this.audience = audience;
            return this;
        }

        Notification eventsAsObject() {
            this.eventsAsString = false;
            return this;
        }

        String sign() {
            var claims = new JWTClaimsSet.Builder()
                    .issuer(ISSUER)
                    .audience(audience)
                    .issueTime(new Date())
                    .jwtID(UUID.randomUUID().toString())
                    .claim("events", eventsAsString ? JSONObjectUtils.toJSONString(events) : events)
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

    static final class IdToken {

        private RSAKey key = SIGNING_KEY;
        private String issuer = ISSUER;
        private String audience = CLIENT_ID;
        private String subject = "001234." + UUID.randomUUID().toString().replace("-", "") + ".1234";
        private String email = UUID.randomUUID().toString().replace("-", "").substring(0, 10)
                + "@privaterelay.appleid.com";
        private Object emailVerified = "true";
        private Object privateEmail = "true";
        private String nonce;
        private Instant issuedAt = Instant.now();
        private Instant expiresAt = issuedAt.plusSeconds(600);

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
            this.privateEmail = email != null && email.endsWith("@privaterelay.appleid.com") ? "true" : "false";
            return this;
        }

        IdToken emailVerified(Object emailVerified) {
            this.emailVerified = emailVerified;
            return this;
        }

        IdToken nonce(String nonce) {
            this.nonce = nonce;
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
                    .claim("is_private_email", privateEmail)
                    .claim("nonce", nonce)
                    .claim("nonce_supported", true)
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
