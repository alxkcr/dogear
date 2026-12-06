package com.alexkuchar.dogear.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "authors")
class Author {

    @Id
    private UUID id;

    private String openLibraryKey;

    private String name;

    private String bio;

    private String birthDate;

    private String deathDate;

    protected Author() {
    }

    UUID id() {
        return id;
    }

    String openLibraryKey() {
        return openLibraryKey;
    }

    String name() {
        return name;
    }

    String bio() {
        return bio;
    }

    String birthDate() {
        return birthDate;
    }

    String deathDate() {
        return deathDate;
    }
}
