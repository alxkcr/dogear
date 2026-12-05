package com.alexkuchar.dogear.catalog.importing;

enum KeyKind {
    WORK("/works/OL", 'W'),
    EDITION("/books/OL", 'M'),
    AUTHOR("/authors/OL", 'A');

    private final String prefix;
    private final char suffix;

    KeyKind(String prefix, char suffix) {
        this.prefix = prefix;
        this.suffix = suffix;
    }

    boolean matches(String key) {
        return number(key) > 0;
    }

    long number(String key) {
        return number(key, 0, key == null ? 0 : key.length());
    }

    long number(CharSequence text, int start, int end) {
        if (text == null) {
            return -1;
        }
        var digitsStart = start + prefix.length();
        var digitsEnd = end - 1;
        if (digitsEnd <= digitsStart || digitsEnd - digitsStart > 18 || text.charAt(digitsEnd) != suffix) {
            return -1;
        }
        for (var i = 0; i < prefix.length(); i++) {
            if (text.charAt(start + i) != prefix.charAt(i)) {
                return -1;
            }
        }
        long value = 0;
        for (var i = digitsStart; i < digitsEnd; i++) {
            var c = text.charAt(i);
            if (c < '0' || c > '9') {
                return -1;
            }
            value = value * 10 + (c - '0');
        }
        return value == 0 ? -1 : value;
    }

    String key(long number) {
        return prefix + number + suffix;
    }
}
