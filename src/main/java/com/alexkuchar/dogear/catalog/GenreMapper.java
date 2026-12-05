package com.alexkuchar.dogear.catalog;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class GenreMapper {

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9]+");

    private static final List<String> IGNORED_SUBJECTS = List.of(
            "history and criticism", "criticism and interpretation");

    private static final List<Rule> RULES = List.of(
            rule(Genre.FANTASY, "fantasy", "fantasia", "wizards", "dragons", "elves", "imaginary wars and battles",
                    "sword and sorcery"),
            rule(Genre.SCIENCE_FICTION, "science fiction", "ciencia ficcion", "sci fi", "life on other planets",
                    "interplanetary voyages", "dystopia", "dystopias", "dystopian", "time travel", "space opera",
                    "extraterrestrial beings", "cyberpunk", "utopia", "utopias"),
            rule(Genre.MYSTERY, "mystery", "mysteries", "misterio", "detective", "detectives", "crime fiction",
                    "fiction+crime", "private investigators", "hercule poirot", "sherlock holmes"),
            rule(Genre.THRILLER, "thriller", "thrillers", "suspense", "code and cipher stories"),
            rule(Genre.HORROR, "horror", "ghost stories", "zombies"),
            rule(Genre.ROMANCE, "romance", "romantic", "love stories", "enemies to lovers")
                    .unless("romance languages", "romance literature", "romance philology"),
            rule(Genre.HISTORICAL_FICTION, "historical+fiction", "historical+romance", "historical novel",
                    "history+fiction"),
            rule(Genre.ADVENTURE, "adventure", "adventures", "adventurers", "sea stories"),
            rule(Genre.HUMOR, "humor", "humour", "humorous", "satire", "comedy"),
            rule(Genre.CLASSICS, "classic", "classics", "classic literature", "classical literature",
                    "great books of the western world").unless("cars", "automobiles"),
            rule(Genre.POETRY, "poetry", "poems", "poesia", "poesie"),
            rule(Genre.DRAMA, "drama", "plays", "tragedy", "tragedies", "theater", "theatre"),
            rule(Genre.COMICS, "comics", "comic books", "graphic novels", "manga"),
            rule(Genre.YOUNG_ADULT, "young adult", "ya", "teen fiction"),
            rule(Genre.CHILDREN, "juvenile", "juvenil", "children s fiction", "children s stories",
                    "children s literature", "children s books", "picture books", "stories in rhyme",
                    "nursery rhymes", "toy and movable books").unless("delinquency", "delinquents", "justice"),
            rule(Genre.BIOGRAPHY, "biography", "biographies", "biografia", "autobiography", "autobiographies",
                    "memoir", "memoirs"),
            rule(Genre.HISTORY, "history", "historia", "histoire").unless("natural history", "fiction"),
            rule(Genre.SCIENCE, "science", "sciences", "physics", "chemistry", "biology", "astronomy",
                    "cosmology", "mathematics", "calculus", "anatomy", "neuroscience", "neurosciences",
                    "natural history")
                    .unless("fiction", "political science", "social science", "social sciences",
                            "christian science"),
            rule(Genre.PSYCHOLOGY, "psychology", "psychologie", "psicologia", "emotional intelligence",
                    "thought and thinking"),
            rule(Genre.PHILOSOPHY, "philosophy", "philosophie", "filosofia", "ethics", "existentialism", "stoics",
                    "stoicism", "metaphysics"),
            rule(Genre.RELIGION, "religion", "religious", "christianity", "christian life", "spiritual life",
                    "spirituality", "buddhism", "islam", "judaism", "bible", "theology"),
            rule(Genre.SELF_HELP, "self help", "self improvement", "self actualization", "self realization",
                    "personal development", "personal growth", "conduct of life", "success", "motivation",
                    "time management", "stress management"),
            rule(Genre.BUSINESS, "business", "management", "entrepreneurship", "leadership", "marketing",
                    "economics", "finance", "investments", "investing", "commerce", "vocational guidance")
                    .unless("time management", "stress management"),
            rule(Genre.POLITICS, "politics", "political science", "government", "democracy", "race relations",
                    "social justice").unless("fiction"),
            rule(Genre.TRAVEL, "travel", "travels", "guidebooks").unless("time travel", "fiction"),
            rule(Genre.COOKING, "cooking", "cookery", "cookbooks", "recipes", "baking"));

    private GenreMapper() {
    }

    public static Set<Genre> genresOf(Collection<String> subjects) {
        var genres = EnumSet.noneOf(Genre.class);
        for (var subject : subjects) {
            var words = normalize(subject);
            if (IGNORED_SUBJECTS.stream().anyMatch(phrase -> contains(words, phrase))) {
                continue;
            }
            for (var rule : RULES) {
                if (rule.matches(words)) {
                    genres.add(rule.genre());
                }
            }
        }
        return genres;
    }

    private static String normalize(String subject) {
        var folded = COMBINING_MARKS.matcher(Normalizer.normalize(subject, Normalizer.Form.NFD)).replaceAll("");
        return " " + NON_ALPHANUMERIC.matcher(folded.toLowerCase(Locale.ROOT)).replaceAll(" ").strip() + " ";
    }

    private static boolean contains(String words, String phrase) {
        return words.contains(" " + phrase + " ");
    }

    private static Rule rule(Genre genre, String... patterns) {
        var alternatives = Arrays.stream(patterns).map(pattern -> List.of(pattern.split("\\+"))).toList();
        return new Rule(genre, alternatives, List.of());
    }

    private record Rule(Genre genre, List<List<String>> alternatives, List<String> exclusions) {

        Rule unless(String... phrases) {
            return new Rule(genre, alternatives, List.of(phrases));
        }

        boolean matches(String words) {
            return alternatives.stream().anyMatch(all -> all.stream().allMatch(phrase -> contains(words, phrase)))
                    && exclusions.stream().noneMatch(phrase -> contains(words, phrase));
        }
    }
}
