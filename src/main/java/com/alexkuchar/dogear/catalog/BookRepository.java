package com.alexkuchar.dogear.catalog;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface BookRepository extends JpaRepository<Book, UUID> {

    Page<Book> findByGenresContaining(Genre genre, Pageable pageable);

    Page<Book> findByAuthorKeysContaining(String authorKey, Pageable pageable);
}
