package com.alexkuchar.dogear;

import com.alexkuchar.dogear.accounts.AppleIdServer;
import com.alexkuchar.dogear.accounts.GoogleJwksServer;
import com.alexkuchar.dogear.covers.CoversApiServer;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.HeaderConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Import;

import static io.restassured.RestAssured.given;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import({TestcontainersConfiguration.class, TestClockConfiguration.class, TestEndpoints.class,
        GoogleJwksServer.class, AppleIdServer.class, CoversApiServer.class})
public abstract class ApiTest {

    protected static final String PASSWORD = "correct horse battery";

    private static final String FORWARDED_FOR = "X-Forwarded-For";
    private static final AtomicInteger IP_SEQUENCE = new AtomicInteger();

    @LocalServerPort
    private int port;

    @Autowired
    private MutableClock clock;

    @Autowired
    private CacheManager caches;

    @Value("${dogear.admin.email}")
    private String adminEmail;

    @Value("${dogear.admin.password}")
    private String adminPassword;

    @BeforeEach
    void resetClockAndCachesAndConfigureRestAssured() {
        clock.reset();
        caches.getCacheNames().forEach(name -> caches.getCache(name).clear());
        RestAssured.port = port;
        RestAssured.config = RestAssuredConfig.config()
                .headerConfig(HeaderConfig.headerConfig().overwriteHeadersWithName(FORWARDED_FOR));
        RestAssured.requestSpecification = new RequestSpecBuilder().addHeader(FORWARDED_FOR, uniqueIp()).build();
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    protected static String uniqueIp() {
        var n = IP_SEQUENCE.incrementAndGet();
        return "198.18." + (n >> 8 & 0xff) + "." + (n & 0xff);
    }

    protected static String uniqueEmail() {
        return "reader-" + UUID.randomUUID() + "@example.com";
    }

    protected static void registerUser(String email) {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", PASSWORD, "displayName", "Ada"))
                .when().post("/api/v1/auth/register")
                .then().statusCode(200);
    }

    protected static String accessToken(String email, String password) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", password))
                .when().post("/api/v1/auth/login")
                .then().statusCode(200)
                .extract().path("accessToken");
    }

    protected static String userAccessToken() {
        var email = uniqueEmail();
        registerUser(email);
        return accessToken(email, PASSWORD);
    }

    protected String adminAccessToken() {
        return accessToken(adminEmail, adminPassword);
    }
}
