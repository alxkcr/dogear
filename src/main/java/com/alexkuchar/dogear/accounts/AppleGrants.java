package com.alexkuchar.dogear.accounts;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.net.URI;
import java.net.http.HttpClient;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.ECPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.Date;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
class AppleGrants {

    private static final Logger LOG = LoggerFactory.getLogger(AppleGrants.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final Duration CLIENT_SECRET_LIFETIME = Duration.ofMinutes(5);

    private final AppleProperties properties;
    private final AppleIdTokens idTokens;
    private final Clock clock;
    private final RestClient http;
    private final ECPrivateKey clientKey;

    AppleGrants(AppleProperties properties, AppleIdTokens idTokens, Clock clock) {
        this.properties = properties;
        this.idTokens = idTokens;
        this.clock = clock;
        var requestFactory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(TIMEOUT).build());
        requestFactory.setReadTimeout(TIMEOUT);
        this.http = RestClient.builder().requestFactory(requestFactory).build();
        this.clientKey = properties.hasKey() ? parse(properties.privateKey()) : null;
    }

    <T> T redeem(AppleIdTokenRequest request, ProviderIdentity identity, Function<ProviderIdentity, T> use) {
        var redeemed = redeem(request, identity);
        try {
            return use.apply(redeemed);
        } catch (RuntimeException exception) {
            revokeQuietly(redeemed.refreshToken());
            throw exception;
        }
    }

    @ApplicationModuleListener
    void on(ProviderRefreshTokenDiscarded event) {
        if (event.provider() == IdentityProvider.APPLE) {
            revoke(event.refreshToken());
        }
    }

    private ProviderIdentity redeem(AppleIdTokenRequest request, ProviderIdentity identity) {
        var form = clientForm();
        form.add("code", request.authorizationCode());
        form.add("grant_type", "authorization_code");
        TokenResponse response;
        try {
            response = post(properties.tokenUri(), form).body(TokenResponse.class);
        } catch (HttpClientErrorException.BadRequest exception) {
            if ("invalid_client".equals(errorOf(exception))) {
                LOG.error("Apple rejected Dogear's client credentials; check dogear.apple.team-id, key-id and private-key");
                throw new ProviderUnavailableException();
            }
            throw new InvalidAuthorizationCodeException();
        } catch (RestClientException exception) {
            throw new ProviderUnavailableException();
        }
        if (response == null || response.refreshToken() == null || response.idToken() == null
                || !identity.subject().equals(subjectOf(response.idToken()))) {
            throw new InvalidAuthorizationCodeException();
        }
        return identity.withRefreshToken(response.refreshToken());
    }

    private void revoke(String refreshToken) {
        var form = clientForm();
        form.add("token", refreshToken);
        form.add("token_type_hint", "refresh_token");
        try {
            post(properties.revokeUri(), form).toBodilessEntity();
        } catch (HttpClientErrorException exception) {
            LOG.warn("Apple refused to revoke a refresh token: {}", exception.getStatusCode());
        }
    }

    private void revokeQuietly(String refreshToken) {
        try {
            revoke(refreshToken);
        } catch (RestClientException | ProviderUnavailableException exception) {
            LOG.warn("Apple refresh token could not be revoked: {}", exception.getMessage());
        }
    }

    private RestClient.ResponseSpec post(URI uri, LinkedMultiValueMap<String, String> form) {
        return http.post().uri(uri).contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve();
    }

    private String subjectOf(String idToken) {
        try {
            return idTokens.subjectOf(idToken);
        } catch (InvalidIdTokenException exception) {
            return null;
        }
    }

    private static String errorOf(HttpClientErrorException exception) {
        try {
            var error = exception.getResponseBodyAs(ErrorResponse.class);
            return error == null ? null : error.error();
        } catch (RuntimeException unreadable) {
            return null;
        }
    }

    private LinkedMultiValueMap<String, String> clientForm() {
        if (clientKey == null) {
            throw new ProviderUnavailableException();
        }
        var form = new LinkedMultiValueMap<String, String>();
        form.add("client_id", properties.clientId());
        form.add("client_secret", clientSecret());
        return form;
    }

    private String clientSecret() {
        var now = clock.instant();
        var claims = new JWTClaimsSet.Builder()
                .issuer(properties.teamId())
                .subject(properties.clientId())
                .audience(AppleIdTokens.ISSUER)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plus(CLIENT_SECRET_LIFETIME)))
                .build();
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.ES256).keyID(properties.keyId()).build(), claims);
        try {
            jwt.sign(new ECDSASigner(clientKey));
        } catch (JOSEException exception) {
            throw new IllegalStateException("Apple client secret could not be signed", exception);
        }
        return jwt.serialize();
    }

    private static ECPrivateKey parse(String pem) {
        var base64 = pem.strip().replace("\\n", "\n")
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        try {
            return (ECPrivateKey) KeyFactory.getInstance("EC")
                    .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64)));
        } catch (GeneralSecurityException | IllegalArgumentException | ClassCastException exception) {
            throw new IllegalStateException("dogear.apple.private-key must be a PKCS#8 PEM EC private key");
        }
    }

    private record ErrorResponse(String error) {
    }

    private record TokenResponse(@JsonProperty("refresh_token") String refreshToken,
            @JsonProperty("id_token") String idToken) {
    }
}
