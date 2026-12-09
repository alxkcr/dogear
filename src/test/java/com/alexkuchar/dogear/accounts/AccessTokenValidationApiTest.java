package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.TestJwtKeys;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;

class AccessTokenValidationApiTest extends ApiTest {

    private static final String ADMIN_ROUTE = "/api/v1/admin/test/ping";

    private static String adminId;

    @BeforeEach
    void findAdmin() {
        if (adminId == null) {
            adminId = GoogleSignInApiTest.userIdBehind(adminAccessToken());
        }
    }

    @Test
    void acceptsAdminTokenSignedWithTheConfiguredKey() {
        var token = sign(JWSAlgorithm.RS256, new RSASSASigner(TestJwtKeys.SIGNING_KEYS.getPrivate()), validClaims().build());

        callAdminRoute(token, 200);
    }

    @Test
    void rejectsTokenSignedByAnotherKey() {
        var foreignKeys = TestJwtKeys.generate(3072);
        var token = sign(JWSAlgorithm.RS256, new RSASSASigner(foreignKeys.getPrivate()), validClaims().build());

        callAdminRoute(token, 401);
    }

    @Test
    void rejectsHmacTokenKeyedWithThePublicKey() throws JOSEException {
        var publicKeyPem = TestJwtKeys.publicKeyPem(TestJwtKeys.SIGNING_KEYS).getBytes(StandardCharsets.UTF_8);
        var token = sign(JWSAlgorithm.HS256, new MACSigner(publicKeyPem), validClaims().build());

        callAdminRoute(token, 401);
    }

    @Test
    void rejectsUnsignedToken() {
        var token = new PlainJWT(validClaims().build()).serialize();

        callAdminRoute(token, 401);
    }

    @Test
    void rejectsTokenFromAnotherIssuer() {
        var token = sign(JWSAlgorithm.RS256, new RSASSASigner(TestJwtKeys.SIGNING_KEYS.getPrivate()),
                validClaims().issuer("someone-else").build());

        callAdminRoute(token, 401);
    }

    @Test
    void rejectsTokenForAnotherAudience() {
        var token = sign(JWSAlgorithm.RS256, new RSASSASigner(TestJwtKeys.SIGNING_KEYS.getPrivate()),
                validClaims().audience("another-api").build());

        callAdminRoute(token, 401);
    }

    @Test
    void rejectsTokenWithoutExpiry() {
        var token = sign(JWSAlgorithm.RS256, new RSASSASigner(TestJwtKeys.SIGNING_KEYS.getPrivate()),
                validClaims().expirationTime(null).build());

        callAdminRoute(token, 401);
    }

    @Test
    void rejectsTokenOfAnAccountThatNoLongerExists() {
        var token = sign(JWSAlgorithm.RS256, new RSASSASigner(TestJwtKeys.SIGNING_KEYS.getPrivate()),
                validClaims().subject(UUID.randomUUID().toString()).build());

        callAdminRoute(token, 401);
    }

    private static JWTClaimsSet.Builder validClaims() {
        var now = Instant.now();
        return new JWTClaimsSet.Builder()
                .issuer("dogear")
                .audience("dogear-api")
                .subject(adminId)
                .claim("roles", List.of("ADMIN"))
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plus(5, ChronoUnit.MINUTES)));
    }

    private static String sign(JWSAlgorithm algorithm, JWSSigner signer, JWTClaimsSet claims) {
        try {
            var jwt = new SignedJWT(new JWSHeader(algorithm), claims);
            jwt.sign(signer);
            return jwt.serialize();
        } catch (JOSEException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void callAdminRoute(String token, int expectedStatus) {
        given().auth().oauth2(token)
                .when().get(ADMIN_ROUTE)
                .then().statusCode(expectedStatus);
    }
}
