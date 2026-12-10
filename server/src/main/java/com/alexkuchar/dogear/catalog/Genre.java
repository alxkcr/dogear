package com.alexkuchar.dogear.catalog;

public enum Genre {
    FANTASY("Fantasy"),
    SCIENCE_FICTION("Science fiction"),
    MYSTERY("Mystery"),
    THRILLER("Thriller"),
    HORROR("Horror"),
    ROMANCE("Romance"),
    HISTORICAL_FICTION("Historical fiction"),
    ADVENTURE("Adventure"),
    HUMOR("Humor"),
    CLASSICS("Classics"),
    POETRY("Poetry"),
    DRAMA("Drama"),
    COMICS("Comics and graphic novels"),
    YOUNG_ADULT("Young adult"),
    CHILDREN("Children"),
    BIOGRAPHY("Biography and memoir"),
    HISTORY("History"),
    SCIENCE("Science"),
    PSYCHOLOGY("Psychology"),
    PHILOSOPHY("Philosophy"),
    RELIGION("Religion and spirituality"),
    SELF_HELP("Self-help"),
    BUSINESS("Business and economics"),
    POLITICS("Politics and society"),
    TRAVEL("Travel"),
    COOKING("Cooking");

    private final String displayName;

    Genre(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
