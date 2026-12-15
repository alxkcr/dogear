package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.catalog.Genre;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ProfileController.PROFILE_PATH)
class ProfileController {

    static final String PROFILE_PATH = "/api/v1/me";

    private final UserRepository users;
    private final ProfileUpdate profileUpdate;
    private final AccountDeletion accountDeletion;

    ProfileController(UserRepository users, ProfileUpdate profileUpdate, AccountDeletion accountDeletion) {
        this.users = users;
        this.profileUpdate = profileUpdate;
        this.accountDeletion = accountDeletion;
    }

    @GetMapping
    @Transactional(readOnly = true)
    ProfileResponse profile(@AuthenticationPrincipal Jwt jwt) {
        return users.findById(userId(jwt)).map(ProfileResponse::of).orElseThrow();
    }

    @PatchMapping
    @Transactional
    ProfileResponse update(@Valid @RequestBody UpdateProfileRequest request, @AuthenticationPrincipal Jwt jwt) {
        return ProfileResponse.of(profileUpdate.update(userId(jwt), request.toChanges()));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt) {
        accountDeletion.delete(userId(jwt));
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    record UpdateProfileRequest(
            @NullOrNotBlank @Size(max = 50) String displayName,
            List<@NotNull @KnownGenre String> favoriteGenres,
            ProfileVisibility visibility) {

        ProfileUpdate.Changes toChanges() {
            var genres = favoriteGenres == null ? null : favoriteGenres.stream()
                    .map(Genre::valueOf)
                    .collect(Collectors.toCollection(() -> EnumSet.noneOf(Genre.class)));
            return new ProfileUpdate.Changes(displayName, genres, visibility);
        }
    }

    record ProfileResponse(UUID id, String email, boolean emailVerified, String displayName, List<Genre> favoriteGenres,
            ProfileVisibility visibility) {

        static ProfileResponse of(User user) {
            return new ProfileResponse(user.id(), user.email(), user.emailVerified(), user.displayName(), user.favoriteGenres(),
                    user.profileVisibility());
        }
    }
}
