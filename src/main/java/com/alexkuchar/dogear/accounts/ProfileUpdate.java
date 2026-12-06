package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.catalog.Genre;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ProfileUpdate {

    private final UserRepository users;

    ProfileUpdate(UserRepository users) {
        this.users = users;
    }

    @Transactional
    User update(UUID userId, Changes changes) {
        var user = users.findById(userId).orElseThrow();
        if (changes.visibility() == ProfileVisibility.PUBLIC && !user.emailVerified()) {
            throw new EmailNotVerifiedException("Verify your email address before making your profile public.");
        }
        if (changes.displayName() != null) {
            user.rename(changes.displayName().strip());
        }
        if (changes.favoriteGenres() != null) {
            user.replaceFavoriteGenres(changes.favoriteGenres());
        }
        if (changes.visibility() != null) {
            user.changeVisibility(changes.visibility());
        }
        return user;
    }

    record Changes(String displayName, Set<Genre> favoriteGenres, ProfileVisibility visibility) {
    }
}
