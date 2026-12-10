package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.TestJwtKeys;
import io.restassured.http.ContentType;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.jdbc.core.simple.JdbcClient;

import static com.alexkuchar.dogear.accounts.AppInstances.port;
import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtKeyConfigurationApiTest extends ApiTest {

    @Autowired
    private JdbcConnectionDetails database;

    @Autowired
    private JdbcClient jdbc;

    private AppInstances apps;

    @BeforeEach
    void setUpInstances() {
        apps = new AppInstances(database, jdbc);
    }

    @Test
    void refusesToStartWithoutPrivateKey() {
        assertStartupFails("dogear.jwt", "--dogear.jwt.private-key=");
    }

    @Test
    void refusesToStartWithoutPublicKey() {
        assertStartupFails("dogear.jwt", "--dogear.jwt.public-key=");
    }

    @Test
    void refusesToStartWithMalformedPrivateKey() {
        assertStartupFails("dogear.jwt.private-key must be a PKCS#8 PEM RSA private key",
                "--dogear.jwt.private-key=-----BEGIN PRIVATE KEY-----\nbm90IGEga2V5\n-----END PRIVATE KEY-----");
    }

    @Test
    void refusesToStartWhenPublicKeyDoesNotMatchPrivateKey() {
        var otherKeys = TestJwtKeys.generate(3072);

        assertStartupFails("dogear.jwt.public-key does not match dogear.jwt.private-key",
                "--dogear.jwt.public-key=" + TestJwtKeys.publicKeyPem(otherKeys));
    }

    @Test
    void refusesToStartWithKeyShorterThan2048Bits() {
        var weakKeys = TestJwtKeys.generate(1024);

        assertStartupFails("at least 2048 bits",
                "--dogear.jwt.private-key=" + TestJwtKeys.privateKeyPem(weakKeys),
                "--dogear.jwt.public-key=" + TestJwtKeys.publicKeyPem(weakKeys));
    }

    @Test
    void acceptsKeysWithEscapedNewlinesAsSetInEnvironmentVariables() {
        var keys = TestJwtKeys.generate(2048);
        var email = uniqueEmail();

        try (var app = apps.start(apps.sharedDatabase(),
                "--dogear.jwt.private-key=" + TestJwtKeys.privateKeyPem(keys).replace("\n", "\\n"),
                "--dogear.jwt.public-key=" + TestJwtKeys.publicKeyPem(keys).replace("\n", "\\n"))) {
            given().port(port(app)).contentType(ContentType.JSON)
                    .body(Map.of("email", email, "password", PASSWORD, "displayName", "Ada"))
                    .when().post("/api/v1/auth/register")
                    .then().statusCode(200);
            given().port(port(app)).contentType(ContentType.JSON)
                    .body(Map.of("email", email, "password", PASSWORD))
                    .when().post("/api/v1/auth/login")
                    .then().statusCode(200);
        }
    }

    private void assertStartupFails(String reason, String... overrides) {
        assertThatThrownBy(() -> apps.start(apps.sharedDatabase(), overrides).close())
                .hasStackTraceContaining(reason);
    }
}
