package com.alexkuchar.dogear.shared;

import java.net.URI;

public final class ProblemTypes {

    private static final String BASE = "https://api.usedogear.com/problems/";

    private ProblemTypes() {
    }

    public static URI of(String name) {
        return URI.create(BASE + name);
    }
}
