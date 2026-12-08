package com.alexkuchar.dogear.tracking;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface ProgressEntryRepository extends JpaRepository<ProgressEntry, Long> {

    @Query("""
            SELECT entry FROM ProgressEntry entry WHERE entry.id IN (
                SELECT max(latest.id) FROM ProgressEntry latest
                WHERE latest.sessionId IN :sessionIds
                GROUP BY latest.sessionId)
            """)
    List<ProgressEntry> latestOf(Collection<UUID> sessionIds);

    Page<ProgressEntry> findBySessionId(UUID sessionId, Pageable pageable);
}
