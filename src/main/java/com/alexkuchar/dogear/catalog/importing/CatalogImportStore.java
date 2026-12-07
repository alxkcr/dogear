package com.alexkuchar.dogear.catalog.importing;

import com.alexkuchar.dogear.catalog.GenreMapper;
import java.sql.Timestamp;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class CatalogImportStore {

    private static final int MAX_REDIRECT_HOPS = 10;
    private static final int TEXT_COLUMN_LENGTH = 100;
    private static final int STREAM_FETCH_SIZE = 10_000;

    private final JdbcClient jdbc;
    private final NamedParameterJdbcTemplate batch;
    private final JdbcTemplate streaming;
    private final Clock clock;

    CatalogImportStore(JdbcClient jdbc, NamedParameterJdbcTemplate batch, DataSource dataSource, Clock clock) {
        this.jdbc = jdbc;
        this.batch = batch;
        this.streaming = new JdbcTemplate(dataSource);
        this.streaming.setFetchSize(STREAM_FETCH_SIZE);
        this.clock = clock;
    }

    void clearRedirects() {
        jdbc.sql("TRUNCATE open_library_redirects").update();
    }

    void addRedirects(List<Redirect> redirects) {
        batch.batchUpdate("""
                INSERT INTO open_library_redirects (source_key, target_key) VALUES (:source, :target)
                ON CONFLICT (source_key) DO UPDATE SET target_key = EXCLUDED.target_key
                """, redirects.stream()
                .map(redirect -> new MapSqlParameterSource()
                        .addValue("source", redirect.source())
                        .addValue("target", redirect.target()))
                .toArray(SqlParameterSource[]::new));
    }

    void flattenRedirectChains() {
        for (var hop = 0; hop < MAX_REDIRECT_HOPS; hop++) {
            var updated = jdbc.sql("""
                    UPDATE open_library_redirects r SET target_key = t.target_key
                    FROM open_library_redirects t
                    WHERE r.target_key = t.source_key AND r.source_key <> t.source_key
                    """).update();
            if (updated == 0) {
                return;
            }
        }
    }

    void withWorkRedirects(Consumer<Stream<Redirect>> action) {
        try (var redirects = streaming.queryForStream(
                "SELECT source_key, target_key FROM open_library_redirects WHERE source_key LIKE '/works/%'",
                (row, number) -> new Redirect(row.getString(1), row.getString(2)))) {
            action.accept(redirects);
        }
    }

    void replaceSelection(List<String> workKeys) {
        jdbc.sql("TRUNCATE catalog_import_selection").update();
        var rows = new ArrayList<SqlParameterSource>(workKeys.size());
        for (var rank = 0; rank < workKeys.size(); rank++) {
            rows.add(new MapSqlParameterSource().addValue("key", workKeys.get(rank)).addValue("rank", rank + 1));
        }
        batch.batchUpdate("INSERT INTO catalog_import_selection (work_key, rank) VALUES (:key, :rank)",
                rows.toArray(SqlParameterSource[]::new));
    }

    Set<String> selection() {
        return new HashSet<>(jdbc.sql("SELECT work_key FROM catalog_import_selection").query(String.class).list());
    }

    Map<String, String> selectedWorksByAlias() {
        var aliases = new HashMap<String, String>();
        jdbc.sql("""
                SELECT work_key, work_key FROM catalog_import_selection
                UNION ALL
                SELECT r.source_key, r.target_key FROM open_library_redirects r
                JOIN catalog_import_selection s ON s.work_key = r.target_key
                """).query(row -> {
            aliases.put(row.getString(1), row.getString(2));
        });
        return aliases;
    }

    Set<String> referencedAuthors() {
        return new HashSet<>(jdbc.sql("SELECT DISTINCT author_key FROM book_authors").query(String.class).list());
    }

    void upsertWorks(List<WorkRecord> works) {
        var now = Timestamp.from(clock.instant());
        batch.batchUpdate("""
                INSERT INTO books (id, open_library_key, title, description, first_publish_year, subjects, cover_ids,
                                   source, created_at, updated_at)
                VALUES (gen_random_uuid(), :key, :title, :description, :year, :subjects, :covers, 'SEED', :now, :now)
                ON CONFLICT (open_library_key) DO UPDATE SET
                    title = EXCLUDED.title,
                    description = EXCLUDED.description,
                    first_publish_year = EXCLUDED.first_publish_year,
                    subjects = EXCLUDED.subjects,
                    cover_ids = EXCLUDED.cover_ids,
                    updated_at = EXCLUDED.updated_at
                """, works.stream()
                .map(work -> new MapSqlParameterSource()
                        .addValue("key", work.key())
                        .addValue("title", work.title())
                        .addValue("description", work.description())
                        .addValue("year", work.firstPublishYear())
                        .addValue("subjects", work.subjects().toArray(String[]::new))
                        .addValue("covers", work.coverIds().toArray(Long[]::new))
                        .addValue("now", now))
                .toArray(SqlParameterSource[]::new));
        replaceAuthorLinks(works);
        replaceGenres(works);
    }

    SavedBook saveOnDemand(WorkRecord work, List<AuthorRecord> authors, List<EditionRecord> editions) {
        upsertAuthors(authors);
        var created = jdbc.sql("""
                INSERT INTO books (id, open_library_key, title, description, first_publish_year, subjects, cover_ids,
                                   source, created_at, updated_at)
                VALUES (gen_random_uuid(), :key, :title, :description, :year, :subjects, :covers, 'ON_DEMAND', :now,
                        :now)
                ON CONFLICT (open_library_key) DO NOTHING
                RETURNING id
                """)
                .param("key", work.key())
                .param("title", work.title())
                .param("description", work.description())
                .param("year", work.firstPublishYear())
                .param("subjects", work.subjects().toArray(String[]::new))
                .param("covers", work.coverIds().toArray(Long[]::new))
                .param("now", Timestamp.from(clock.instant()))
                .query(UUID.class)
                .optional();
        if (created.isPresent()) {
            replaceAuthorLinks(List.of(work));
            replaceGenres(List.of(work));
        }
        if (!editions.isEmpty()) {
            upsertEditions(editions.stream().map(edition -> new EditionOfWork(edition, work.key())).toList());
        }
        return created.map(id -> new SavedBook(id, true)).orElseGet(() -> new SavedBook(
                jdbc.sql("SELECT id FROM books WHERE open_library_key = ?").param(work.key()).query(UUID.class)
                        .single(), false));
    }

    record SavedBook(UUID id, boolean created) {
    }

    private void replaceGenres(List<WorkRecord> works) {
        jdbc.sql("""
                DELETE FROM book_genres WHERE book_id IN (SELECT id FROM books WHERE open_library_key IN (:keys))
                """).param("keys", works.stream().map(WorkRecord::key).toList()).update();
        var rows = new ArrayList<SqlParameterSource>();
        for (var work : works) {
            for (var genre : GenreMapper.genresOf(work.subjects())) {
                rows.add(new MapSqlParameterSource().addValue("work", work.key()).addValue("genre", genre.name()));
            }
        }
        batch.batchUpdate("""
                INSERT INTO book_genres (book_id, genre)
                SELECT id, :genre FROM books WHERE open_library_key = :work
                """, rows.toArray(SqlParameterSource[]::new));
    }

    private void replaceAuthorLinks(List<WorkRecord> works) {
        var workKeys = works.stream().map(WorkRecord::key).toList();
        jdbc.sql("""
                DELETE FROM book_authors WHERE book_id IN (SELECT id FROM books WHERE open_library_key IN (:keys))
                """).param("keys", workKeys).update();
        var redirects = redirectsFor(works.stream().flatMap(work -> work.authorKeys().stream()).toList());
        var links = new ArrayList<SqlParameterSource>();
        for (var work : works) {
            var authors = work.authorKeys().stream().map(key -> redirects.getOrDefault(key, key)).distinct().toList();
            for (var position = 0; position < authors.size(); position++) {
                links.add(new MapSqlParameterSource()
                        .addValue("work", work.key())
                        .addValue("position", position)
                        .addValue("author", authors.get(position)));
            }
        }
        batch.batchUpdate("""
                INSERT INTO book_authors (book_id, position, author_key)
                SELECT id, :position, :author FROM books WHERE open_library_key = :work
                """, links.toArray(SqlParameterSource[]::new));
    }

    private Map<String, String> redirectsFor(Collection<String> keys) {
        if (keys.isEmpty()) {
            return Map.of();
        }
        var redirects = new HashMap<String, String>();
        jdbc.sql("SELECT source_key, target_key FROM open_library_redirects WHERE source_key IN (:keys)")
                .param("keys", Set.copyOf(keys))
                .query(row -> {
                    redirects.put(row.getString(1), row.getString(2));
                });
        return redirects;
    }

    void upsertAuthors(List<AuthorRecord> authors) {
        var now = Timestamp.from(clock.instant());
        batch.batchUpdate("""
                INSERT INTO authors (id, open_library_key, name, bio, birth_date, death_date, created_at, updated_at)
                VALUES (gen_random_uuid(), :key, :name, :bio, :birthDate, :deathDate, :now, :now)
                ON CONFLICT (open_library_key) DO UPDATE SET
                    name = EXCLUDED.name,
                    bio = EXCLUDED.bio,
                    birth_date = EXCLUDED.birth_date,
                    death_date = EXCLUDED.death_date,
                    updated_at = EXCLUDED.updated_at
                """, authors.stream()
                .map(author -> new MapSqlParameterSource()
                        .addValue("key", author.key())
                        .addValue("name", author.name())
                        .addValue("bio", author.bio())
                        .addValue("birthDate", truncate(author.birthDate()))
                        .addValue("deathDate", truncate(author.deathDate()))
                        .addValue("now", now))
                .toArray(SqlParameterSource[]::new));
    }

    void upsertEditions(List<EditionOfWork> editions) {
        var now = Timestamp.from(clock.instant());
        var rows = editions.stream()
                .map(match -> new MapSqlParameterSource()
                        .addValue("key", match.edition().key())
                        .addValue("work", match.workKey())
                        .addValue("isbn", match.edition().isbn13())
                        .addValue("publisher", match.edition().publisher())
                        .addValue("language", truncate(match.edition().language(), 16))
                        .addValue("publishDate", truncate(match.edition().publishDate()))
                        .addValue("year", match.edition().publishYear())
                        .addValue("pages", match.edition().pageCount())
                        .addValue("now", now))
                .toArray(SqlParameterSource[]::new);
        batch.batchUpdate("""
                INSERT INTO editions (id, open_library_key, book_id, isbn_13, publisher, language, publish_date,
                                      page_count, created_at, updated_at)
                SELECT gen_random_uuid(), :key, id, :isbn, :publisher, :language, :publishDate, :pages, :now, :now
                FROM books WHERE open_library_key = :work
                ON CONFLICT (open_library_key) DO UPDATE SET
                    book_id = EXCLUDED.book_id,
                    isbn_13 = EXCLUDED.isbn_13,
                    publisher = EXCLUDED.publisher,
                    language = EXCLUDED.language,
                    publish_date = EXCLUDED.publish_date,
                    page_count = EXCLUDED.page_count,
                    updated_at = EXCLUDED.updated_at
                """, rows);
        replaceIsbns(editions.stream().map(EditionOfWork::edition).toList());
        batch.batchUpdate("""
                UPDATE books SET first_publish_year = LEAST(first_publish_year, CAST(:year AS integer))
                WHERE open_library_key = :work AND CAST(:year AS integer) IS NOT NULL
                """, rows);
    }

    private void replaceIsbns(List<EditionRecord> editions) {
        jdbc.sql("""
                DELETE FROM edition_isbns
                WHERE edition_id IN (SELECT id FROM editions WHERE open_library_key IN (:keys))
                """).param("keys", editions.stream().map(EditionRecord::key).toList()).update();
        var rows = new ArrayList<SqlParameterSource>();
        for (var edition : editions) {
            for (var isbn : edition.isbns()) {
                rows.add(new MapSqlParameterSource().addValue("isbn", isbn).addValue("key", edition.key()));
            }
        }
        batch.batchUpdate("""
                INSERT INTO edition_isbns (isbn_13, edition_id)
                SELECT :isbn, id FROM editions WHERE open_library_key = :key
                ON CONFLICT (isbn_13) DO UPDATE SET edition_id = EXCLUDED.edition_id
                WHERE EXISTS (
                    SELECT 1 FROM editions claimant, editions holder
                    WHERE claimant.id = EXCLUDED.edition_id AND holder.id = edition_isbns.edition_id
                      AND (length(claimant.open_library_key), claimant.open_library_key COLLATE "C")
                        < (length(holder.open_library_key), holder.open_library_key COLLATE "C"))
                """, rows.toArray(SqlParameterSource[]::new));
    }

    private static String truncate(String value) {
        return truncate(value, TEXT_COLUMN_LENGTH);
    }

    private static String truncate(String value, int length) {
        return value == null || value.length() <= length ? value : value.substring(0, length);
    }
}
