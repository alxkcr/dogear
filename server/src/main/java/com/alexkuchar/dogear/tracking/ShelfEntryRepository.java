package com.alexkuchar.dogear.tracking;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface ShelfEntryRepository extends JpaRepository<ShelfEntry, UUID> {

    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO shelf_entries (id, user_id, book_id, status, created_at, updated_at)
            VALUES (:id, :userId, :bookId, :status, :now, :now)
            ON CONFLICT (user_id, book_id) DO NOTHING
            """)
    int insertUnlessShelved(UUID id, UUID userId, UUID bookId, String status, Instant now);

    Optional<ShelfEntry> findByUserIdAndBookId(UUID userId, UUID bookId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT entry FROM ShelfEntry entry WHERE entry.userId = :userId AND entry.bookId = :bookId")
    Optional<ShelfEntry> lockByUserIdAndBookId(UUID userId, UUID bookId);

    Page<ShelfEntry> findByUserId(UUID userId, Pageable pageable);

    Page<ShelfEntry> findByUserIdAndStatus(UUID userId, ShelfStatus status, Pageable pageable);

    @Modifying
    @Query("DELETE FROM ShelfEntry entry WHERE entry.userId = :userId AND entry.bookId = :bookId")
    int deleteByUserIdAndBookId(UUID userId, UUID bookId);

    @Modifying
    @Query("DELETE FROM ShelfEntry entry WHERE entry.userId = :userId")
    int deleteByUserId(UUID userId);
}
