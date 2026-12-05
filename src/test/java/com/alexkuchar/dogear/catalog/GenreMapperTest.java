package com.alexkuchar.dogear.catalog;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.alexkuchar.dogear.catalog.Genre.CHILDREN;
import static com.alexkuchar.dogear.catalog.Genre.FANTASY;
import static com.alexkuchar.dogear.catalog.Genre.HISTORICAL_FICTION;
import static com.alexkuchar.dogear.catalog.Genre.HISTORY;
import static com.alexkuchar.dogear.catalog.Genre.POLITICS;
import static com.alexkuchar.dogear.catalog.Genre.ROMANCE;
import static com.alexkuchar.dogear.catalog.Genre.SCIENCE;
import static com.alexkuchar.dogear.catalog.Genre.SCIENCE_FICTION;
import static org.assertj.core.api.Assertions.assertThat;

class GenreMapperTest {

    @Test
    void mapsAPlainGenreSubject() {
        assertThat(GenreMapper.genresOf(List.of("Fantasy"))).containsExactly(FANTASY);
    }

    @Test
    void readsCompoundAndPunctuatedSubjects() {
        assertThat(GenreMapper.genresOf(List.of("Fiction, fantasy, general"))).containsExactly(FANTASY);
        assertThat(GenreMapper.genresOf(List.of("FICTION / Science Fiction / General")))
                .containsExactly(SCIENCE_FICTION);
        assertThat(GenreMapper.genresOf(List.of("science-fiction"))).containsExactly(SCIENCE_FICTION);
        assertThat(GenreMapper.genresOf(List.of("Science Fiction & Fantasy")))
                .containsExactly(FANTASY, SCIENCE_FICTION);
    }

    @Test
    void ignoresAccents() {
        assertThat(GenreMapper.genresOf(List.of("Ciencia-ficción"))).containsExactly(SCIENCE_FICTION);
        assertThat(GenreMapper.genresOf(List.of("Fantasía"))).containsExactly(FANTASY);
    }

    @Test
    void matchesWholeWordsOnly() {
        assertThat(GenreMapper.genresOf(List.of("Fantasyland (Imaginary place)"))).isEmpty();
    }

    @Test
    void scienceFictionAndPoliticalScienceAreNotScience() {
        assertThat(GenreMapper.genresOf(List.of("Science"))).containsExactly(SCIENCE);
        assertThat(GenreMapper.genresOf(List.of("Popular works, science"))).containsExactly(SCIENCE);
        assertThat(GenreMapper.genresOf(List.of("Science fiction"))).containsExactly(SCIENCE_FICTION);
        assertThat(GenreMapper.genresOf(List.of("Political science"))).containsExactly(POLITICS);
    }

    @Test
    void literaryCriticismIsNotHistory() {
        assertThat(GenreMapper.genresOf(List.of("History"))).containsExactly(HISTORY);
        assertThat(GenreMapper.genresOf(List.of("World War, 1939-1945, history"))).containsExactly(HISTORY);
        assertThat(GenreMapper.genresOf(List.of("History and criticism"))).isEmpty();
    }

    @Test
    void historicalFictionNeedsBothWords() {
        assertThat(GenreMapper.genresOf(List.of("Historical fiction"))).containsExactly(HISTORICAL_FICTION);
        assertThat(GenreMapper.genresOf(List.of("Fiction, historical, general"))).containsExactly(HISTORICAL_FICTION);
        assertThat(GenreMapper.genresOf(List.of("Fiction, romance, historical, regency")))
                .containsExactly(ROMANCE, HISTORICAL_FICTION);
        assertThat(GenreMapper.genresOf(List.of("Historical geography"))).isEmpty();
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(delimiter = '|', textBlock = """
            Fantasy fiction                          | FANTASY
            Wizards                                  | FANTASY
            Dragons                                  | FANTASY
            Imaginary wars and battles               | FANTASY
            Fiction, fantasy, epic                   | FANTASY
            Life on other planets                    | SCIENCE_FICTION
            Interplanetary voyages                   | SCIENCE_FICTION
            Dystopias                                | SCIENCE_FICTION
            Time travel                              | SCIENCE_FICTION
            Utopias                                  | SCIENCE_FICTION
            Detective and mystery stories            | MYSTERY
            Mystery and detective stories            | MYSTERY
            Hercule Poirot (Fictitious character)    | MYSTERY
            Crime fiction                            | MYSTERY
            Fiction, thrillers, suspense             | THRILLER
            Psychological thriller                   | THRILLER
            Suspense fiction                         | THRILLER
            Code and cipher stories                  | THRILLER
            Horror tales                             | HORROR
            Ghost stories                            | HORROR
            Fiction, horror                          | HORROR
            Love stories                             | ROMANCE
            Fiction, romance, contemporary           | ROMANCE
            Enemies to lovers                        | ROMANCE
            Historical novel                         | HISTORICAL_FICTION
            Adventure and adventurers, fiction       | ADVENTURE
            Action & Adventure                       | ADVENTURE
            Sea stories                              | ADVENTURE
            Humorous stories                         | HUMOR
            Wit and humor                            | HUMOR
            Satire                                   | HUMOR
            Classic Literature                       | CLASSICS
            Classics                                 | CLASSICS
            great_books_of_the_western_world         | CLASSICS
            Poetry                                   | POETRY
            Poetry (poetic works by one author)      | POETRY
            American poetry                          | POETRY
            Drama                                    | DRAMA
            English drama                            | DRAMA
            Tragedies                                | DRAMA
            Comic books, strips, etc.                | COMICS
            Graphic novels                           | COMICS
            Cartoons and comics                      | COMICS
            Manga                                    | COMICS
            Young adult fiction                      | YOUNG_ADULT
            YA                                       | YOUNG_ADULT
            Juvenile fiction                         | CHILDREN
            Children's fiction                       | CHILDREN
            Children's stories, English              | CHILDREN
            Juvenile literature                      | CHILDREN
            Ficción juvenil                          | CHILDREN
            Stories in rhyme                         | CHILDREN
            Picture books                            | CHILDREN
            Biography                                | BIOGRAPHY
            Biography & Autobiography                | BIOGRAPHY
            Memoirs                                  | BIOGRAPHY
            Historia                                 | HISTORY
            Natural history                          | SCIENCE
            Astronomy                                | SCIENCE
            Evolution (Biology)                      | SCIENCE
            Physics                                  | SCIENCE
            Anatomy                                  | SCIENCE
            Calculus                                 | SCIENCE
            Psychology                               | PSYCHOLOGY
            Psychologie                              | PSYCHOLOGY
            Applied psychology                       | PSYCHOLOGY
            Emotional intelligence                   | PSYCHOLOGY
            Thought and thinking                     | PSYCHOLOGY
            Philosophy                               | PHILOSOPHY
            Ethics                                   | PHILOSOPHY
            Existentialism                           | PHILOSOPHY
            Stoics                                   | PHILOSOPHY
            Christianity                             | RELIGION
            Spiritual life                           | RELIGION
            Buddhism                                 | RELIGION
            Bible                                    | RELIGION
            Self-help techniques                     | SELF_HELP
            Self-improvement                         | SELF_HELP
            Personal development                     | SELF_HELP
            Conduct of life                          | SELF_HELP
            Success                                  | SELF_HELP
            Time management                          | SELF_HELP
            Business                                 | BUSINESS
            Management                               | BUSINESS
            Entrepreneurship                         | BUSINESS
            Finance, personal                        | BUSINESS
            Investments                              | BUSINESS
            Economics                                | BUSINESS
            Vocational guidance                      | BUSINESS
            Politics and government                  | POLITICS
            World politics                           | POLITICS
            Race relations                           | POLITICS
            Travel                                   | TRAVEL
            Voyages and travels                      | TRAVEL
            Description and travel                   | TRAVEL
            Cooking                                  | COOKING
            Cookery                                  | COOKING
            Recipes                                  | COOKING
            """)
    void mapsCommonOpenLibrarySubjects(String subject, String genres) {
        var expected = Arrays.stream(genres.split(",")).map(String::strip).map(Genre::valueOf).toList();

        assertThat(GenreMapper.genresOf(List.of(subject))).containsExactlyInAnyOrderElementsOf(expected);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Fiction
            New York Times bestseller
            Open Library Staff Picks
            Friendship
            Interpersonal relations
            Large type books
            Romans, nouvelles
            Juvenile delinquency
            Political fiction
            Science fiction, history and criticism
            Magic tricks
            award:hugo_award=novel
            Romance languages
            Romance literature
            Classic cars
            """)
    void leavesGenreNeutralSubjectsUnmapped(String subject) {
        assertThat(GenreMapper.genresOf(List.of(subject))).isEmpty();
    }

    @Test
    void aBookCanHaveSeveralGenres() {
        var subjects = List.of("Fiction", "Juvenile fiction", "Wizards", "Magic", "Schools", "Friendship",
                "Fantasy fiction", "Children's fiction", "England, fiction");

        assertThat(GenreMapper.genresOf(subjects)).containsExactly(FANTASY, CHILDREN);
    }

    @Test
    void noSubjectsMeanNoGenres() {
        assertThat(GenreMapper.genresOf(List.of())).isEmpty();
        assertThat(GenreMapper.genresOf(List.of("", "  "))).isEmpty();
    }
}
