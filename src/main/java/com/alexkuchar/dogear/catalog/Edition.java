package com.alexkuchar.dogear.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "editions")
class Edition {

    @Id
    private UUID id;

    private String openLibraryKey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id")
    private Book book;

    @Column(name = "isbn_13")
    private String isbn13;

    private String publisher;

    private String language;

    private String publishDate;

    private Integer pageCount;

    protected Edition() {
    }

    UUID id() {
        return id;
    }

    String openLibraryKey() {
        return openLibraryKey;
    }

    Book book() {
        return book;
    }

    String isbn13() {
        return isbn13;
    }

    String publisher() {
        return publisher;
    }

    String language() {
        return language;
    }

    String publishDate() {
        return publishDate;
    }

    Integer pageCount() {
        return pageCount;
    }
}
