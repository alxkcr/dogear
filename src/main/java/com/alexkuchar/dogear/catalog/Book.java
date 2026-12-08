package com.alexkuchar.dogear.catalog;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "books")
class Book {

    @Id
    private UUID id;

    private String openLibraryKey;

    private String title;

    private String description;

    private Integer firstPublishYear;

    @JdbcTypeCode(SqlTypes.ARRAY)
    private List<String> subjects = new ArrayList<>();

    @ElementCollection
    @BatchSize(size = 100)
    @CollectionTable(name = "book_authors", joinColumns = @JoinColumn(name = "book_id"))
    @OrderColumn(name = "position")
    @Column(name = "author_key")
    private List<String> authorKeys = new ArrayList<>();

    @ElementCollection
    @BatchSize(size = 100)
    @CollectionTable(name = "book_genres", joinColumns = @JoinColumn(name = "book_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "genre")
    private Set<Genre> genres = EnumSet.noneOf(Genre.class);

    @Column(insertable = false, updatable = false)
    private BigDecimal averageRating;

    @Column(insertable = false, updatable = false)
    private int reviewCount;

    protected Book() {
    }

    UUID id() {
        return id;
    }

    String openLibraryKey() {
        return openLibraryKey;
    }

    String title() {
        return title;
    }

    String description() {
        return description;
    }

    Integer firstPublishYear() {
        return firstPublishYear;
    }

    List<String> subjects() {
        return subjects;
    }

    List<String> authorKeys() {
        return authorKeys;
    }

    Double averageRating() {
        return averageRating == null ? null : averageRating.doubleValue();
    }

    int reviewCount() {
        return reviewCount;
    }

    List<Genre> sortedGenres() {
        return genres.stream().sorted().toList();
    }
}
