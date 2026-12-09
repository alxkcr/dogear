package com.alexkuchar.dogear.accounts;

record AppleNotification(Type type, String subject, String email) {

    enum Type {
        CONSENT_REVOKED, ACCOUNT_DELETED, EMAIL_ENABLED, EMAIL_DISABLED, UNKNOWN;

        static Type of(String name) {
            return switch (name) {
                case "consent-revoked" -> CONSENT_REVOKED;
                case "account-delete", "account-deleted" -> ACCOUNT_DELETED;
                case "email-enabled" -> EMAIL_ENABLED;
                case "email-disabled" -> EMAIL_DISABLED;
                default -> UNKNOWN;
            };
        }
    }
}
