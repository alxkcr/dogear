package com.alexkuchar.dogear.catalog;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface EditionRepository extends JpaRepository<Edition, UUID> {

    @Query(value = """
            SELECT e.* FROM editions e
            JOIN edition_isbns i ON i.edition_id = e.id
            WHERE i.isbn_13 = :isbn13
            """, nativeQuery = true)
    Optional<Edition> findByIsbn13(String isbn13);
}
