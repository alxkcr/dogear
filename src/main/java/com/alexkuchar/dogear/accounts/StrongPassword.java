package com.alexkuchar.dogear.accounts;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = StrongPassword.Validator.class)
@interface StrongPassword {

    String message() default "is too weak";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    interface Candidate {

        String email();

        String password();
    }

    class Validator implements ConstraintValidator<StrongPassword, Candidate> {

        @Override
        public boolean isValid(Candidate candidate, ConstraintValidatorContext context) {
            return PasswordPolicy.violation(candidate.password(), candidate.email())
                    .map(reason -> {
                        context.disableDefaultConstraintViolation();
                        context.buildConstraintViolationWithTemplate(reason)
                                .addPropertyNode("password")
                                .addConstraintViolation();
                        return false;
                    })
                    .orElse(true);
        }
    }
}
