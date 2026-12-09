package com.alexkuchar.dogear.accounts;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

@Component
@EnableConfigurationProperties(AppleProperties.class)
class AppleIdTokens {

    static final String ISSUER = "https://appleid.apple.com";
    private static final Duration CLOCK_SKEW = Duration.ofMinutes(1);

    private final JwtDecoder decoder;

    AppleIdTokens(AppleProperties properties, Clock clock) {
        this.decoder = decoder(properties, clock, true,
                new JwtClaimValidator<String>(JwtClaimNames.SUB, subject -> subject != null && !subject.isBlank()));
    }

    static JwtDecoder decoder(AppleProperties properties, Clock clock, boolean expiryRequired,
            OAuth2TokenValidator<Jwt> claimsValidator) {
        var timestamps = new JwtTimestampValidator(CLOCK_SKEW);
        timestamps.setClock(clock);
        timestamps.setAllowEmptyExpiryClaim(!expiryRequired);
        var decoder = NimbusJwtDecoder.withJwkSetUri(properties.jwkSetUri().toString())
                .jwsAlgorithm(SignatureAlgorithm.RS256)
                .build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                timestamps,
                new JwtClaimValidator<String>(JwtClaimNames.ISS, ISSUER::equals),
                new JwtClaimValidator<List<String>>(JwtClaimNames.AUD,
                        audience -> audience != null && audience.contains(properties.clientId())),
                claimsValidator));
        return decoder;
    }

    ProviderIdentity verify(AppleIdTokenRequest request) {
        var jwt = decode(request.idToken());
        if (!nonceMatches(jwt.getClaimAsString("nonce"), request.nonce())) {
            throw new InvalidIdTokenException();
        }
        return new ProviderIdentity(IdentityProvider.APPLE, jwt.getSubject(), jwt.getClaimAsString("email"),
                isTrue(jwt.getClaims().get("email_verified")), request.name());
    }

    String subjectOf(String idToken) {
        return decode(idToken).getSubject();
    }

    private static boolean nonceMatches(String nonceClaim, String rawNonce) {
        if (nonceClaim == null || rawNonce == null) {
            return nonceClaim == null && rawNonce == null;
        }
        try {
            var hash = MessageDigest.getInstance("SHA-256").digest(rawNonce.getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(HexFormat.of().formatHex(hash).getBytes(StandardCharsets.US_ASCII),
                    nonceClaim.getBytes(StandardCharsets.US_ASCII));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private Jwt decode(String idToken) {
        try {
            return decoder.decode(idToken);
        } catch (JwtException exception) {
            throw new InvalidIdTokenException();
        }
    }

    private static boolean isTrue(Object claim) {
        return Boolean.TRUE.equals(claim) || "true".equals(claim);
    }
}
