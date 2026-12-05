package com.alexkuchar.dogear.accounts;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

@Component
class AccessTokens {

    static final String ISSUER = "dogear";
    static final String AUDIENCE = "dogear-api";
    static final String ROLES_CLAIM = "roles";
    static final Duration TIME_TO_LIVE = Duration.ofMinutes(15);

    private final JwtEncoder encoder;
    private final Clock clock;

    AccessTokens(JwtEncoder encoder, Clock clock) {
        this.encoder = encoder;
        this.clock = clock;
    }

    AccessToken issueFor(User user) {
        var issuedAt = clock.instant();
        var claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .audience(List.of(AUDIENCE))
                .subject(user.id().toString())
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plus(TIME_TO_LIVE))
                .claim(ROLES_CLAIM, List.of(user.role().name()))
                .build();
        var header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        var jwt = encoder.encode(JwtEncoderParameters.from(header, claims));
        return new AccessToken(jwt.getTokenValue(), TIME_TO_LIVE);
    }

    record AccessToken(String value, Duration timeToLive) {

        @Override
        public String toString() {
            return "AccessToken[value=[REDACTED], timeToLive=" + timeToLive + "]";
        }
    }
}
