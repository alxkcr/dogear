package com.alexkuchar.dogear.catalog.importing;

import com.alexkuchar.dogear.catalog.Isbn;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

final class DumpRecords {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Pattern YEAR = Pattern.compile("(?<!\\d)(\\d{4})(?!\\d)");
    private static final Pattern WORKS_FIELD = Pattern.compile("\"works\"\\s*:\\s*\\[");

    private DumpRecords() {
    }

    static String key(String line) {
        var first = line.indexOf('\t');
        var second = first < 0 ? -1 : line.indexOf('\t', first + 1);
        return second < 0 ? null : line.substring(first + 1, second);
    }

    static List<String> referencedWorks(String line) {
        var field = WORKS_FIELD.matcher(line);
        if (!field.find()) {
            return List.of();
        }
        var start = field.end();
        var end = line.indexOf(']', start);
        if (end < 0) {
            return List.of();
        }
        var works = new ArrayList<String>();
        var cursor = line.indexOf("/works/", start);
        while (cursor >= 0 && cursor < end) {
            var close = line.indexOf('"', cursor);
            if (close < 0 || close > end) {
                break;
            }
            var key = line.substring(cursor, close);
            if (KeyKind.WORK.matches(key)) {
                works.add(key);
            }
            cursor = line.indexOf("/works/", close);
        }
        return works;
    }

    static WorkRecord work(String line) {
        return work(key(line), json(line));
    }

    static WorkRecord work(JsonNode json) {
        return work(text(json.path("key")), json);
    }

    private static WorkRecord work(String workKey, JsonNode json) {
        var authorKeys = new ArrayList<String>();
        for (var role : json.path("authors").values()) {
            var author = role.path("author");
            var key = author.isObject() ? text(author.path("key")) : text(author);
            if (KeyKind.AUTHOR.matches(key)) {
                authorKeys.add(key);
            }
        }
        var coverIds = new ArrayList<Long>();
        for (var cover : json.path("covers").values()) {
            if (cover.isNumber() && cover.asLong() > 0) {
                coverIds.add(cover.asLong());
            }
        }
        return new WorkRecord(
                workKey,
                text(json.path("title")),
                textValue(json.path("description")),
                strings(json.path("subjects")),
                coverIds,
                authorKeys,
                year(text(json.path("first_publish_date"))));
    }

    static EditionRecord edition(String line) {
        return edition(key(line), json(line));
    }

    static EditionRecord edition(JsonNode json) {
        return edition(text(json.path("key")), json);
    }

    private static EditionRecord edition(String editionKey, JsonNode json) {
        var workKeys = new ArrayList<String>();
        for (var work : json.path("works").values()) {
            var key = text(work.path("key"));
            if (KeyKind.WORK.matches(key)) {
                workKeys.add(key);
            }
        }
        var language = text(json.path("languages").path(0).path("key"));
        var publishDate = text(json.path("publish_date"));
        var pages = json.path("number_of_pages");
        return new EditionRecord(
                editionKey,
                workKeys,
                isbns(json),
                first(strings(json.path("publishers"))),
                language == null ? null : language.substring(language.lastIndexOf('/') + 1),
                publishDate,
                year(publishDate),
                pages.isNumber() && pages.asInt() > 0 ? pages.asInt() : null);
    }

    static AuthorRecord author(String line) {
        return author(key(line), json(line));
    }

    static AuthorRecord author(JsonNode json) {
        return author(text(json.path("key")), json);
    }

    private static AuthorRecord author(String key, JsonNode json) {
        return new AuthorRecord(
                key,
                text(json.path("name")),
                textValue(json.path("bio")),
                text(json.path("birth_date")),
                text(json.path("death_date")));
    }

    static Redirect redirect(String line) {
        if (!line.startsWith("/type/redirect\t")) {
            return null;
        }
        var location = text(json(line).path("location"));
        return location == null ? null : new Redirect(key(line), location);
    }

    static String redirectTarget(JsonNode json) {
        return "/type/redirect".equals(text(json.path("type").path("key"))) ? text(json.path("location")) : null;
    }

    private static JsonNode json(String line) {
        var start = line.indexOf('{');
        if (start < 0) {
            throw new IllegalArgumentException("Dump line has no JSON column: " + key(line));
        }
        return JSON.readTree(line.substring(start));
    }

    private static List<String> isbns(JsonNode json) {
        var isbns = new LinkedHashSet<String>();
        for (var field : List.of("isbn_13", "isbn_10")) {
            for (var value : strings(json.path(field))) {
                var isbn = Isbn.toIsbn13(value);
                if (isbn != null) {
                    isbns.add(isbn);
                }
            }
        }
        return List.copyOf(isbns);
    }

    private static Integer year(String date) {
        if (date == null) {
            return null;
        }
        var matcher = YEAR.matcher(date);
        return matcher.find() ? Integer.valueOf(matcher.group(1)) : null;
    }

    private static List<String> strings(JsonNode array) {
        var values = new ArrayList<String>();
        for (var value : array.values()) {
            var text = text(value);
            if (text != null && !text.isBlank()) {
                values.add(text.strip());
            }
        }
        return values;
    }

    private static String first(List<String> values) {
        return values.isEmpty() ? null : values.getFirst();
    }

    private static String textValue(JsonNode node) {
        return node.isObject() ? text(node.path("value")) : text(node);
    }

    private static String text(JsonNode node) {
        return node.isString() && !node.stringValue().isBlank() ? node.stringValue() : null;
    }
}
