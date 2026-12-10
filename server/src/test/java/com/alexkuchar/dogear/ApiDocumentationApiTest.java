package com.alexkuchar.dogear;

import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;

class ApiDocumentationApiTest extends ApiTest {

    @Test
    void servesOpenApiDocument() {
        given()
                .when().get("/v3/api-docs")
                .then().statusCode(200)
                .body("openapi", startsWith("3."))
                .body("info.title", equalTo("Dogear API"));
    }

    @Test
    void documentsBearerTokenAuthentication() {
        given()
                .when().get("/v3/api-docs")
                .then().statusCode(200)
                .body("components.securitySchemes.bearerAuth.type", equalTo("http"))
                .body("components.securitySchemes.bearerAuth.scheme", equalTo("bearer"))
                .body("components.securitySchemes.bearerAuth.bearerFormat", equalTo("JWT"));
    }

    @Test
    void documentsRegisterAndLoginAsPublic() {
        given()
                .when().get("/v3/api-docs")
                .then().statusCode(200)
                .body("paths.'/api/v1/auth/register'.post.security", empty())
                .body("paths.'/api/v1/auth/login'.post.security", empty());
    }

    @Test
    void creditsOpenLibrary() {
        given()
                .when().get("/v3/api-docs")
                .then().statusCode(200)
                .body("info.description", containsString("[Open Library](https://openlibrary.org)"));
    }

    @Test
    void namesTheProductionApiHost() {
        given()
                .when().get("/v3/api-docs")
                .then().statusCode(200)
                .body("info.description", containsString("https://api.usedogear.com/api/v1"));
    }

    @Test
    void servesSwaggerUi() {
        given()
                .when().get("/swagger-ui/index.html")
                .then().statusCode(200)
                .contentType(containsString("text/html"));
    }
}
