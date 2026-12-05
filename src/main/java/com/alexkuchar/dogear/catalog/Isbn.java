package com.alexkuchar.dogear.catalog;

public final class Isbn {

    private Isbn() {
    }

    public static String toIsbn13(String raw) {
        if (raw == null) {
            return null;
        }
        var compact = raw.replaceAll("[\\s-]", "").toUpperCase();
        if (compact.matches("97[89]\\d{10}")) {
            return checkDigit13(compact.substring(0, 12)) == compact.charAt(12) ? compact : null;
        }
        if (compact.matches("\\d{9}[\\dX]") && isValidIsbn10(compact)) {
            var body = "978" + compact.substring(0, 9);
            return body + checkDigit13(body);
        }
        return null;
    }

    private static boolean isValidIsbn10(String isbn) {
        var sum = 0;
        for (var i = 0; i < 10; i++) {
            var c = isbn.charAt(i);
            var value = c == 'X' ? 10 : c - '0';
            sum += value * (10 - i);
        }
        return sum % 11 == 0;
    }

    private static char checkDigit13(String twelveDigits) {
        var sum = 0;
        for (var i = 0; i < 12; i++) {
            sum += (twelveDigits.charAt(i) - '0') * (i % 2 == 0 ? 1 : 3);
        }
        return (char) ('0' + (10 - sum % 10) % 10);
    }
}
