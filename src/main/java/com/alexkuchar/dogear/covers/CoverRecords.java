package com.alexkuchar.dogear.covers;

import java.sql.Timestamp;
import java.time.Clock;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class CoverRecords {

    private final JdbcClient jdbc;
    private final Clock clock;

    CoverRecords(JdbcClient jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    Optional<CoverStatus> statusOf(UUID bookId) {
        return jdbc.sql("SELECT status FROM covers WHERE book_id = :bookId")
                .param("bookId", bookId)
                .query((rs, row) -> CoverStatus.valueOf(rs.getString("status")))
                .optional();
    }

    void record(UUID bookId, Long coverId, CoverStatus status) {
        jdbc.sql("""
                INSERT INTO covers (book_id, cover_id, status, updated_at)
                VALUES (:bookId, :coverId, :status, :now)
                ON CONFLICT (book_id) DO UPDATE
                SET cover_id = EXCLUDED.cover_id, status = EXCLUDED.status, updated_at = EXCLUDED.updated_at
                WHERE covers.status <> 'REMOVED' OR EXCLUDED.status = 'REMOVED'
                """)
                .param("bookId", bookId)
                .param("coverId", coverId)
                .param("status", status.name())
                .param("now", Timestamp.from(clock.instant()))
                .update();
    }

    boolean isRemoved(long coverId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM covers WHERE cover_id = :coverId AND status = 'REMOVED')")
                .param("coverId", coverId)
                .query(Boolean.class)
                .single();
    }

    void lock(long coverId) {
        jdbc.sql("SELECT pg_advisory_xact_lock(:coverId)").param("coverId", coverId).query().singleValue();
    }

    void markCoverRemoved(long coverId) {
        lock(coverId);
        jdbc.sql("UPDATE covers SET status = 'REMOVED', updated_at = :now WHERE cover_id = :coverId")
                .param("coverId", coverId)
                .param("now", Timestamp.from(clock.instant()))
                .update();
    }

    Set<UUID> recorded(Collection<UUID> bookIds) {
        if (bookIds.isEmpty()) {
            return Set.of();
        }
        return new HashSet<>(jdbc.sql("SELECT book_id FROM covers WHERE book_id IN (:bookIds)")
                .param("bookIds", bookIds)
                .query(UUID.class)
                .list());
    }

    Map<UUID, Long> storedCoverIds(Collection<UUID> bookIds) {
        var stored = new HashMap<UUID, Long>();
        if (bookIds.isEmpty()) {
            return stored;
        }
        jdbc.sql("SELECT book_id, cover_id FROM covers WHERE status = 'STORED' AND book_id IN (:bookIds)")
                .param("bookIds", bookIds)
                .query(rs -> {
                    stored.put(rs.getObject("book_id", UUID.class), rs.getLong("cover_id"));
                });
        return stored;
    }
}
