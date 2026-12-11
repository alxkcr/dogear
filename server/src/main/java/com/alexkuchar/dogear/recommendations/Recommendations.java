package com.alexkuchar.dogear.recommendations;

import com.alexkuchar.dogear.accounts.UserAccounts;
import com.alexkuchar.dogear.catalog.Genre;
import com.alexkuchar.dogear.reviews.ReaderRatings;
import com.alexkuchar.dogear.search.SimilarBooks;
import com.alexkuchar.dogear.search.SimilarBooks.BookPage;
import com.alexkuchar.dogear.tracking.ShelvedBooks;
import java.io.IOException;
import java.util.EnumSet;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class Recommendations {

    private final ShelvedBooks shelvedBooks;
    private final ReaderRatings ratings;
    private final UserAccounts accounts;
    private final SimilarBooks similarBooks;

    Recommendations(ShelvedBooks shelvedBooks, ReaderRatings ratings, UserAccounts accounts,
            SimilarBooks similarBooks) {
        this.shelvedBooks = shelvedBooks;
        this.ratings = ratings;
        this.accounts = accounts;
        this.similarBooks = similarBooks;
    }

    BookPage forReader(UUID userId, Genre genre, int page, int size) throws IOException {
        var profile = TasteProfile.of(shelvedBooks.of(userId), ratings.of(userId));
        var genres = EnumSet.noneOf(Genre.class);
        if (genre != null) {
            genres.add(genre);
        } else if (profile.isCold()) {
            genres.addAll(accounts.favoriteGenres(userId));
        }
        if (profile.isCold()) {
            return similarBooks.topRated(genres, profile.excluded(), page, size);
        }
        return similarBooks.like(profile.liked(), profile.disliked(), profile.excluded(), genres, page, size);
    }
}
