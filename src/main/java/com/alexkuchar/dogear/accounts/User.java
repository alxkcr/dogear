package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.catalog.Genre;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "users")
class User {

    @Id
    private UUID id;

    private String email;

    private String displayName;

    private String passwordHash;

    @Enumerated(EnumType.STRING)
    private Role role;

    private Instant createdAt;

    private boolean emailVerified;

    private boolean emailDeliverable = true;

    @Enumerated(EnumType.STRING)
    private ProfileVisibility profileVisibility = ProfileVisibility.PRIVATE;

    @ElementCollection
    @CollectionTable(name = "user_favorite_genres", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "genre")
    private Set<Genre> favoriteGenres = EnumSet.noneOf(Genre.class);

    protected User() {
    }

    UUID id() {
        return id;
    }

    String email() {
        return email;
    }

    String displayName() {
        return displayName;
    }

    String passwordHash() {
        return passwordHash;
    }

    Role role() {
        return role;
    }

    boolean emailVerified() {
        return emailVerified;
    }

    boolean emailDeliverable() {
        return emailDeliverable;
    }

    ProfileVisibility profileVisibility() {
        return profileVisibility;
    }

    List<Genre> favoriteGenres() {
        return favoriteGenres.stream().sorted().toList();
    }

    void rename(String displayName) {
        this.displayName = displayName;
    }

    void replaceFavoriteGenres(Set<Genre> genres) {
        favoriteGenres.clear();
        favoriteGenres.addAll(genres);
    }

    void changeVisibility(ProfileVisibility visibility) {
        this.profileVisibility = visibility;
    }
}
