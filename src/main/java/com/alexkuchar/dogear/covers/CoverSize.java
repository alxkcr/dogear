package com.alexkuchar.dogear.covers;

enum CoverSize {

    MEDIUM("M"),
    LARGE("L");

    private final String suffix;

    CoverSize(String suffix) {
        this.suffix = suffix;
    }

    String suffix() {
        return suffix;
    }

    String key(long coverId) {
        return coverId + "-" + suffix + ".jpg";
    }
}
