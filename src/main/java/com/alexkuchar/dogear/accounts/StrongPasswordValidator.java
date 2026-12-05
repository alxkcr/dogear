package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.accounts.AuthController.RegisterRequest;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Errors;
import org.springframework.validation.FieldError;
import org.springframework.validation.Validator;

final class StrongPasswordValidator implements Validator {

    private static final String FIELD = "password";

    @Override
    public boolean supports(Class<?> type) {
        return RegisterRequest.class.isAssignableFrom(type);
    }

    @Override
    public void validate(Object target, Errors errors) {
        var request = (RegisterRequest) target;
        var result = (BindingResult) errors;
        PasswordPolicy.violation(request.password(), request.email()).ifPresent(reason ->
                result.addError(new FieldError(result.getObjectName(), FIELD, null, false,
                        result.resolveMessageCodes("StrongPassword", FIELD), null, reason)));
    }
}
