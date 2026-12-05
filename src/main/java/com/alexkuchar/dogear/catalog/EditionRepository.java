package com.alexkuchar.dogear.catalog;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface EditionRepository extends JpaRepository<Edition, UUID> {

    Page<Edition> findByBookId(UUID bookId, Pageable pageable);
}
