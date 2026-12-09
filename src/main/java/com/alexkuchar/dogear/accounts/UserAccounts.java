package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.catalog.Genre;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class UserAccounts {

    private final UserRepository users;

    UserAccounts(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public boolean emailVerified(UUID userId) {
        return users.findById(userId).map(User::emailVerified).orElse(false);
    }

    @Transactional(readOnly = true)
    public Optional<String> publicDisplayName(UUID userId) {
        return users.findById(userId)
                .filter(user -> user.profileVisibility() == ProfileVisibility.PUBLIC)
                .map(User::displayName);
    }

    @Transactional(readOnly = true)
    public List<Genre> favoriteGenres(UUID userId) {
        return users.findById(userId).map(User::favoriteGenres).orElse(List.of());
    }

    @Transactional(readOnly = true)
    public Map<UUID, String> displayNames(Collection<UUID> userIds) {
        return users.findAllById(userIds).stream().collect(Collectors.toMap(User::id, User::displayName));
    }
}
