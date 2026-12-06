package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.Mailpit;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;

class ProfileApiTest extends ApiTest {

    @Autowired
    private Mailpit mailpit;

    @Test
    void newProfileIsPrivateWithoutFavoriteGenres() {
        var email = uniqueEmail();
        registerUser(email);

        profile(accessToken(email, PASSWORD))
                .then().statusCode(200)
                .body("email", equalTo(email))
                .body("emailVerified", equalTo(false))
                .body("displayName", equalTo("Ada"))
                .body("favoriteGenres", empty())
                .body("visibility", equalTo("PRIVATE"));
    }

    @Test
    void patchChangesOnlyTheFieldsItContains() {
        var token = userAccessToken();

        update(token, Map.of("favoriteGenres", List.of("HORROR", "FANTASY")))
                .then().statusCode(200)
                .body("displayName", equalTo("Ada"))
                .body("favoriteGenres", contains("FANTASY", "HORROR"));

        update(token, Map.of("displayName", "Grace"))
                .then().statusCode(200)
                .body("displayName", equalTo("Grace"))
                .body("favoriteGenres", contains("FANTASY", "HORROR"))
                .body("visibility", equalTo("PRIVATE"));

        profile(token)
                .then().statusCode(200)
                .body("displayName", equalTo("Grace"))
                .body("favoriteGenres", contains("FANTASY", "HORROR"));
    }

    @Test
    void emptyListClearsFavoriteGenres() {
        var token = userAccessToken();
        update(token, Map.of("favoriteGenres", List.of("POETRY"))).then().statusCode(200);

        update(token, Map.of("favoriteGenres", List.of()))
                .then().statusCode(200)
                .body("favoriteGenres", empty());
    }

    @Test
    void unknownGenreIsRejectedWithFieldErrorAndNothingChanges() {
        var token = userAccessToken();

        update(token, Map.of("displayName", "Grace", "favoriteGenres", List.of("FANTASY", "VAMPIRE_ROMANCE")))
                .then().statusCode(400)
                .contentType("application/problem+json")
                .body("errors.field", contains("favoriteGenres[1]"))
                .body("errors[0].message", containsString("GET /api/v1/genres"));

        profile(token)
                .then().statusCode(200)
                .body("displayName", equalTo("Ada"))
                .body("favoriteGenres", empty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", " "})
    void blankDisplayNameIsRejectedLikeAtRegistration(String displayName) {
        var token = userAccessToken();

        var forUpdate = update(token, Map.of("displayName", displayName))
                .then().statusCode(400)
                .contentType("application/problem+json")
                .body("errors.field", contains("displayName"))
                .extract().jsonPath();

        assertThat(forUpdate.getString("errors[0].message"))
                .isEqualTo(registrationErrorFor(displayName));
        profile(token).then().body("displayName", equalTo("Ada"));
    }

    @Test
    void displayNameLongerThanFiftyCharactersIsRejectedLikeAtRegistration() {
        var token = userAccessToken();
        var tooLong = "a".repeat(51);

        var forUpdate = update(token, Map.of("displayName", tooLong))
                .then().statusCode(400)
                .body("errors.field", contains("displayName"))
                .extract().jsonPath();

        assertThat(forUpdate.getString("errors[0].message")).isEqualTo(registrationErrorFor(tooLong));
        update(token, Map.of("displayName", "a".repeat(50))).then().statusCode(200);
    }

    @Test
    void unverifiedUserCannotMakeTheirProfilePublic() {
        var token = userAccessToken();

        update(token, Map.of("displayName", "Grace", "visibility", "PUBLIC"))
                .then().statusCode(403)
                .contentType("application/problem+json")
                .body("type", equalTo("https://dogear.alexkuchar.com/problems/email-not-verified"));

        profile(token)
                .then().statusCode(200)
                .body("displayName", equalTo("Ada"))
                .body("visibility", equalTo("PRIVATE"));
    }

    @Test
    void verifiedUserCanMakeTheirProfilePublicAndPrivateAgain() {
        var email = uniqueEmail();
        registerUser(email);
        EmailVerificationApiTest.follow(EmailVerificationApiTest.linkIn(mailpit.awaitMessageTo(email)))
                .then().statusCode(200);
        var token = accessToken(email, PASSWORD);

        update(token, Map.of("visibility", "PUBLIC"))
                .then().statusCode(200)
                .body("emailVerified", equalTo(true))
                .body("visibility", equalTo("PUBLIC"));
        profile(token).then().body("visibility", equalTo("PUBLIC"));

        update(token, Map.of("visibility", "PRIVATE"))
                .then().statusCode(200)
                .body("visibility", equalTo("PRIVATE"));
        profile(token).then().body("visibility", equalTo("PRIVATE"));
    }

    @Test
    void unverifiedUserCanKeepTheirProfilePrivate() {
        update(userAccessToken(), Map.of("visibility", "PRIVATE"))
                .then().statusCode(200)
                .body("visibility", equalTo("PRIVATE"));
    }

    @Test
    void requiresAuthentication() {
        given().when().get("/api/v1/me").then().statusCode(401);
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("displayName", "Grace"))
                .when().patch("/api/v1/me")
                .then().statusCode(401);
    }

    private static Response update(String accessToken, Map<String, ?> changes) {
        return given()
                .auth().oauth2(accessToken)
                .contentType(ContentType.JSON)
                .body(changes)
                .when().patch("/api/v1/me");
    }

    private static String registrationErrorFor(String displayName) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", uniqueEmail(), "password", PASSWORD, "displayName", displayName))
                .when().post("/api/v1/auth/register")
                .then().statusCode(400)
                .extract().jsonPath()
                .getString("errors.find { it.field == 'displayName' }.message");
    }

    private static Response profile(String accessToken) {
        return given().auth().oauth2(accessToken).when().get("/api/v1/me");
    }
}
