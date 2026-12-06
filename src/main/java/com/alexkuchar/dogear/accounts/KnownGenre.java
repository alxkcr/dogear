package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.catalog.Genre;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Target(ElementType.TYPE_USE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = KnownGenre.Validator.class)
@interface KnownGenre {

    String message() default "must be a genre ID from GET /api/v1/genres";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    final class Validator implements ConstraintValidator<KnownGenre, String> {

        private static final Set<String> IDS = Arrays.stream(Genre.values())
                .map(Genre::name)
                .collect(Collectors.toUnmodifiableSet());

        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            return value == null || IDS.contains(value);
        }
    }
}
