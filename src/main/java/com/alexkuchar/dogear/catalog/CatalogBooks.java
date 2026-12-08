package com.alexkuchar.dogear.catalog;

import java.math.BigDecimal;
import java.sql.Array;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class CatalogBooks {

    private static final UUID BEFORE_ALL_IDS = new UUID(0, 0);
    private static final RowMapper<BookCoverId> BOOK_COVER_ID = (rs, row) ->
            new BookCoverId(rs.getObject("id", UUID.class), rs.getObject("cover_id", Long.class));

    private final JdbcClient jdbc;

    CatalogBooks(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<CatalogBook> page(UUID after, int limit) {
        return books("WHERE b.id > :after ORDER BY b.id LIMIT :limit", Map.of(
                "after", after == null ? BEFORE_ALL_IDS : after,
                "limit", limit));
    }

    public Optional<CatalogBook> byId(UUID id) {
        return books("WHERE b.id = :id", Map.of("id", id)).stream().findFirst();
    }

    public List<CatalogBook> byIds(Collection<UUID> ids) {
        return ids.isEmpty() ? List.of() : books("WHERE b.id IN (:ids)", Map.of("ids", ids));
    }

    private List<CatalogBook> books(String condition, Map<String, ?> params) {
        var rows = jdbc.sql("""
                SELECT b.id, b.title, b.description, b.subjects, b.first_publish_year, b.average_rating, b.review_count,
                       ARRAY(SELECT g.genre FROM book_genres g WHERE g.book_id = b.id ORDER BY g.genre) AS genres,
                       ARRAY(SELECT DISTINCT e.language FROM editions e
                             WHERE e.book_id = b.id AND e.language IS NOT NULL ORDER BY e.language) AS languages
                FROM books b
                """ + condition)
                .params(params)
                .query((rs, row) -> new BookRow(
                        rs.getObject("id", UUID.class),
                        rs.getString("title"),
                        rs.getString("description"),
                        strings(rs.getArray("subjects")),
                        rs.getObject("first_publish_year", Integer.class),
                        averageRating(rs.getBigDecimal("average_rating")),
                        rs.getInt("review_count"),
                        strings(rs.getArray("genres")),
                        strings(rs.getArray("languages"))))
                .list();
        if (rows.isEmpty()) {
            return List.of();
        }
        var authors = authorsOf(rows.stream().map(BookRow::id).toList());
        return rows.stream()
                .map(row -> new CatalogBook(row.id(), row.title(), row.description(), row.subjects(),
                        authors.getOrDefault(row.id(), List.of()),
                        row.firstPublishYear(), row.genres().stream().map(Genre::valueOf).toList(), row.languages(),
                        row.averageRating(), row.reviewCount()))
                .toList();
    }

    public List<BookCoverId> coverIds(UUID after, int limit) {
        return jdbc.sql("""
                SELECT id, cover_ids[1] AS cover_id FROM books
                WHERE id > :after AND cardinality(cover_ids) > 0
                ORDER BY id
                LIMIT :limit
                """)
                .param("after", after == null ? BEFORE_ALL_IDS : after)
                .param("limit", limit)
                .query(BOOK_COVER_ID)
                .list();
    }

    public Optional<BookCoverId> coverIdOf(UUID bookId) {
        return jdbc.sql("SELECT id, cover_ids[1] AS cover_id FROM books WHERE id = :id")
                .param("id", bookId)
                .query(BOOK_COVER_ID)
                .optional();
    }

    public Optional<CatalogEdition> edition(UUID bookId, UUID editionId) {
        return jdbc.sql("SELECT id, page_count FROM editions WHERE id = :id AND book_id = :bookId")
                .param("id", editionId)
                .param("bookId", bookId)
                .query((rs, row) -> new CatalogEdition(rs.getObject("id", UUID.class),
                        rs.getObject("page_count", Integer.class)))
                .optional();
    }

    private Map<UUID, List<CatalogBook.Author>> authorsOf(List<UUID> bookIds) {
        var authors = new HashMap<UUID, List<CatalogBook.Author>>();
        jdbc.sql("""
                SELECT ba.book_id, a.id, a.name
                FROM book_authors ba
                JOIN authors a ON a.open_library_key = ba.author_key
                WHERE ba.book_id IN (:bookIds)
                ORDER BY ba.book_id, ba.position
                """)
                .param("bookIds", bookIds)
                .query(rs -> {
                    authors.computeIfAbsent(rs.getObject("book_id", UUID.class), id -> new ArrayList<>())
                            .add(new CatalogBook.Author(rs.getObject("id", UUID.class), rs.getString("name")));
                });
        return authors;
    }

    private static Double averageRating(BigDecimal value) {
        return value == null ? null : value.doubleValue();
    }

    private static List<String> strings(Array array) throws SQLException {
        return Arrays.asList((String[]) array.getArray());
    }

    private record BookRow(UUID id, String title, String description, List<String> subjects,
            Integer firstPublishYear, Double averageRating, int reviewCount, List<String> genres,
            List<String> languages) {
    }

    public record CatalogBook(
            UUID id,
            String title,
            String description,
            List<String> subjects,
            List<Author> authors,
            Integer firstPublishYear,
            List<Genre> genres,
            List<String> languages,
            Double averageRating,
            int reviewCount) {

        public record Author(UUID id, String name) {
        }
    }

    public record CatalogEdition(UUID id, Integer pageCount) {
    }

    public record BookCoverId(UUID bookId, Long coverId) {
    }
}
