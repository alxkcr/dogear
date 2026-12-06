package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.catalog.Genre;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ProfileController.PROFILE_PATH)
class ProfileController {

    static final String PROFILE_PATH = "/api/v1/me";

    private final UserRepository users;
    private final ProfileUpdate profileUpdate;

    ProfileController(UserRepository users, ProfileUpdate profileUpdate) {
        this.users = users;
        this.profileUpdate = profileUpdate;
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

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    record UpdateProfileRequest(
            @Pattern(regexp = "(?s).*\\S.*", message = "{jakarta.validation.constraints.NotBlank.message}")
            @Size(max = 50) String displayName,
            List<@NotNull @KnownGenre String> favoriteGenres,
            ProfileVisibility visibility) {

        ProfileUpdate.Changes toChanges() {
            var genres = favoriteGenres == null ? null : EnumSet.noneOf(Genre.class);
            if (genres != null) {
                favoriteGenres.forEach(genre -> genres.add(Genre.valueOf(genre)));
            }
            return new ProfileUpdate.Changes(displayName, genres, visibility);
        }
    }

    record ProfileResponse(String email, boolean emailVerified, String displayName, List<Genre> favoriteGenres,
            ProfileVisibility visibility) {

        static ProfileResponse of(User user) {
            return new ProfileResponse(user.email(), user.emailVerified(), user.displayName(), user.favoriteGenres(),
                    user.profileVisibility());
        }
    }
}
