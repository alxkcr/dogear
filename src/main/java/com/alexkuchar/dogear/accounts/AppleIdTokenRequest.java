package com.alexkuchar.dogear.accounts;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record AppleIdTokenRequest(
        @NotBlank @Size(max = 8192) String idToken,
        @NotBlank @Size(max = 1024) String authorizationCode,
        @Size(max = 256) String nonce,
        @Size(max = 200) String name) {

    @Override
    public String toString() {
        return "AppleIdTokenRequest[[REDACTED]]";
    }
}
