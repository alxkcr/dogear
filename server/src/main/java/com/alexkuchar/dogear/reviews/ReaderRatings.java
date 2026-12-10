package com.alexkuchar.dogear.reviews;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class ReaderRatings {

    private final JdbcClient jdbc;

    ReaderRatings(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Map<UUID, Integer> of(UUID userId) {
        var ratings = new HashMap<UUID, Integer>();
        jdbc.sql("SELECT book_id, rating FROM reviews WHERE user_id = :userId")
                .param("userId", userId)
                .query(rs -> {
                    ratings.put(rs.getObject("book_id", UUID.class), rs.getInt("rating"));
                });
        return ratings;
    }
}
