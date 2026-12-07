package com.alexkuchar.dogear.reviews;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface ReviewRepository extends JpaRepository<Review, UUID> {

    Page<Review> findByBookIdAndHiddenFalse(UUID bookId, Pageable pageable);
}
