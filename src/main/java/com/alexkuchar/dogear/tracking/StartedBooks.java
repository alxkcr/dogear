package com.alexkuchar.dogear.tracking;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class StartedBooks {

    private final JdbcClient jdbc;

    StartedBooks(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public boolean hasStarted(UUID userId, UUID bookId) {
        return jdbc.sql("""
                SELECT EXISTS (
                    SELECT 1 FROM shelf_entries
                    WHERE user_id = :userId AND book_id = :bookId
                      AND status IN ('READING', 'READ', 'DID_NOT_FINISH'))
                """)
                .param("userId", userId)
                .param("bookId", bookId)
                .query(Boolean.class)
                .single();
    }
}
