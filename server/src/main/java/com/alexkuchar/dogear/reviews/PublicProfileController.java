package com.alexkuchar.dogear.reviews;

import com.alexkuchar.dogear.catalog.BookCovers.Cover;
import com.alexkuchar.dogear.catalog.CatalogBooks.CatalogBook;
import com.alexkuchar.dogear.tracking.ShelfStatus;
import com.alexkuchar.dogear.tracking.UserShelves;
import java.time.Instant;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PublicProfileController {

    private final PublicProfiles profiles;

    PublicProfileController(PublicProfiles profiles) {
        this.profiles = profiles;
    }

    @GetMapping("/api/v1/profiles/{userId}")
    PublicProfileResponse profile(@PathVariable UUID userId) {
        return PublicProfileResponse.of(profiles.get(userId));
    }

    record PublicProfileResponse(String displayName, Map<ShelfStatus, List<ShelvedBookResponse>> shelves,
            List<ProfileReviewResponse> reviews, List<UserShelves.YearCount> booksReadPerYear) {

        static PublicProfileResponse of(PublicProfiles.Profile profile) {
            var shelves = Arrays.stream(ShelfStatus.values()).collect(Collectors.toMap(Function.identity(),
                    status -> profile.shelves().books().stream()
                            .filter(shelved -> shelved.status() == status)
                            .map(ShelvedBookResponse::of)
                            .toList(),
                    (first, second) -> first, () -> new EnumMap<>(ShelfStatus.class)));
            return new PublicProfileResponse(profile.displayName(), shelves,
                    profile.reviews().stream().map(ProfileReviewResponse::of).toList(),
                    profile.shelves().booksReadPerYear());
        }
    }

    record ShelvedBookResponse(BookResponse book, Instant addedAt, Instant updatedAt) {

        static ShelvedBookResponse of(UserShelves.ShelvedBook shelved) {
            return new ShelvedBookResponse(BookResponse.of(shelved.book(), shelved.cover()), shelved.addedAt(),
                    shelved.updatedAt());
        }
    }

    record BookResponse(UUID id, String title, List<CatalogBook.Author> authors, Cover cover) {

        static BookResponse of(CatalogBook book, Cover cover) {
            return new BookResponse(book.id(), book.title(), book.authors(), cover);
        }
    }

    record ProfileReviewResponse(UUID id, UUID bookId, int rating, String text, boolean spoiler, Instant createdAt,
            Instant updatedAt) {

        static ProfileReviewResponse of(Review review) {
            return new ProfileReviewResponse(review.id(), review.bookId(), review.rating(), review.text(),
                    review.spoiler(), review.createdAt(), review.updatedAt());
        }
    }
}
