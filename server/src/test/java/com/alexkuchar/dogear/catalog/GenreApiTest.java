package com.alexkuchar.dogear.catalog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

class GenreApiTest extends CatalogApiTest {

    private static final String ATOMIC_HABITS = "/works/OL17930368W";
    private static final String DUNE = "/works/OL893414W";

    private static String admin;

    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void importCatalogOnce() {
        if (admin == null) {
            admin = adminAccessToken();
            importCatalog(admin);
        }
    }

    @Test
    void bookDetailShowsGenresMappedFromSubjects() {
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/{id}", bookId(ATOMIC_HABITS))
                .then().statusCode(200)
                .body("genres", containsInAnyOrder("PSYCHOLOGY", "SELF_HELP", "BUSINESS"))
                .body("subjects", hasItem("Habit breaking"));
    }

    @Test
    void readersCanListTheFixedGenres() {
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/genres")
                .then().statusCode(200)
                .body("size()", equalTo(26))
                .body("[0].id", equalTo("FANTASY"))
                .body("[0].name", equalTo("Fantasy"))
                .body("find { it.id == 'SCIENCE_FICTION' }.name", equalTo("Science fiction"));
    }

    @Test
    void readersCanBrowseAGenrePageByPage() {
        var reader = userAccessToken();

        var first = given()
                .auth().oauth2(reader)
                .queryParam("size", 5)
                .when().get("/api/v1/genres/{genre}/books", "SCIENCE_FICTION")
                .then().statusCode(200)
                .body("content.size()", equalTo(5))
                .body("page.number", equalTo(0))
                .body("page.size", equalTo(5))
                .extract().jsonPath();
        var total = first.getInt("page.totalElements");
        var pages = first.getInt("page.totalPages");
        assertThat(total).isGreaterThan(5);

        var titles = new ArrayList<String>();
        for (var page = 0; page < pages; page++) {
            titles.addAll(given()
                    .auth().oauth2(reader)
                    .queryParam("page", page)
                    .queryParam("size", 5)
                    .when().get("/api/v1/genres/{genre}/books", "SCIENCE_FICTION")
                    .then().statusCode(200)
                    .extract().jsonPath().<String>getList("content.title"));
        }

        assertThat(titles).hasSize(total).contains("Dune", "The Hunger Games").doesNotContain("The Hobbit");
        assertThat(titles).isSortedAccordingTo(Comparator.naturalOrder());
    }

    @Test
    void genreListingsShowAuthors() {
        var books = given()
                .auth().oauth2(userAccessToken())
                .queryParam("size", 100)
                .when().get("/api/v1/genres/{genre}/books", "FANTASY")
                .then().statusCode(200)
                .extract().jsonPath();

        assertThat(books.<String>getList("content.find { it.title == 'The Hobbit' }.authors.name"))
                .containsExactly("J.R.R. Tolkien");
    }

    @Test
    void unknownGenreIsNotFound() {
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/genres/{genre}/books", "CYBERPUNK_OPERA")
                .then().statusCode(404)
                .contentType("application/problem+json");
    }

    @Test
    void oversizedPagesAreRejected() {
        given()
                .auth().oauth2(userAccessToken())
                .queryParam("size", 101)
                .when().get("/api/v1/genres/{genre}/books", "FANTASY")
                .then().statusCode(400)
                .contentType("application/problem+json");
    }

    @Test
    void rerunningTheImportReappliesTheMappingRules() {
        var dune = bookId(DUNE);
        jdbc.sql("DELETE FROM book_genres WHERE book_id = ?").param(dune).update();
        jdbc.sql("INSERT INTO book_genres (book_id, genre) VALUES (?, 'COOKING')").param(dune).update();

        var rerun = importCatalog(admin);

        assertThat(rerun.getString("status")).isEqualTo("COMPLETED");
        given()
                .auth().oauth2(userAccessToken())
                .when().get("/api/v1/books/{id}", dune)
                .then().statusCode(200)
                .body("genres", contains("SCIENCE_FICTION"));
    }
}
