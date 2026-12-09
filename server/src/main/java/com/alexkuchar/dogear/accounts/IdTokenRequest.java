package com.alexkuchar.dogear.accounts;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record IdTokenRequest(@NotBlank @Size(max = 8192) String idToken) {

    @Override
    public String toString() {
        return "IdTokenRequest[idToken=[REDACTED]]";
    }
}
