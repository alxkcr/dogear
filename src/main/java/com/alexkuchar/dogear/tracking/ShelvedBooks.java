package com.alexkuchar.dogear.tracking;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class ShelvedBooks {

    private final JdbcClient jdbc;

    ShelvedBooks(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<ShelvedBook> of(UUID userId) {
        return jdbc.sql("""
                SELECT book_id, status, updated_at FROM shelf_entries
                WHERE user_id = :userId
                ORDER BY updated_at DESC, id
                """)
                .param("userId", userId)
                .query((rs, row) -> new ShelvedBook(
                        rs.getObject("book_id", UUID.class),
                        ShelfStatus.valueOf(rs.getString("status")),
                        rs.getTimestamp("updated_at").toInstant()))
                .list();
    }

    public record ShelvedBook(UUID bookId, ShelfStatus status, Instant updatedAt) {
    }
}
