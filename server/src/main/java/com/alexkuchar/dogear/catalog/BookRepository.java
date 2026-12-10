package com.alexkuchar.dogear.catalog;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface BookRepository extends JpaRepository<Book, UUID> {

    Optional<Book> findByOpenLibraryKey(String openLibraryKey);

    Page<Book> findByGenresContaining(Genre genre, Pageable pageable);

    Page<Book> findByAuthorKeysContaining(String authorKey, Pageable pageable);
}
