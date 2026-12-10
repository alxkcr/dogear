package com.alexkuchar.dogear.accounts;

import java.util.UUID;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

class ExistingUserValidator implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error DELETED_ACCOUNT =
            new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "The account no longer exists", null);

    private final UserRepository users;

    ExistingUserValidator(UserRepository users) {
        this.users = users;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        return exists(token.getSubject())
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(DELETED_ACCOUNT);
    }

    private boolean exists(String subject) {
        try {
            return subject != null && users.existsById(UUID.fromString(subject));
        } catch (IllegalArgumentException malformed) {
            return false;
        }
    }
}
