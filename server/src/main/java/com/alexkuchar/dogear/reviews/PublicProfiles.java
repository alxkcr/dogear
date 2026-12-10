package com.alexkuchar.dogear.reviews;

import com.alexkuchar.dogear.accounts.UserAccounts;
import com.alexkuchar.dogear.tracking.UserShelves;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class PublicProfiles {

    private final UserAccounts userAccounts;
    private final UserShelves userShelves;
    private final ReviewRepository reviews;

    PublicProfiles(UserAccounts userAccounts, UserShelves userShelves, ReviewRepository reviews) {
        this.userAccounts = userAccounts;
        this.userShelves = userShelves;
        this.reviews = reviews;
    }

    @Transactional(readOnly = true)
    Profile get(UUID userId) {
        var displayName = userAccounts.publicDisplayName(userId).orElseThrow(ReviewProblems::profileNotFound);
        return new Profile(displayName, userShelves.overview(userId),
                reviews.findByUserIdAndHiddenFalse(userId, Reviews.NEWEST_FIRST));
    }

    record Profile(String displayName, UserShelves.Overview shelves, List<Review> reviews) {
    }
}
