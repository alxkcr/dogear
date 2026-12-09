package com.alexkuchar.dogear.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface AuthorRepository extends JpaRepository<Author, UUID> {

    List<Author> findByOpenLibraryKeyIn(Collection<String> openLibraryKeys);
}
