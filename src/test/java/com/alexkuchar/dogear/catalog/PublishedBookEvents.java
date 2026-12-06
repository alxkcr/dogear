package com.alexkuchar.dogear.catalog;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.event.EventListener;

@TestConfiguration(proxyBeanMethods = false)
public class PublishedBookEvents {

    private final List<Record> events = new CopyOnWriteArrayList<>();

    @EventListener
    void on(BookPersisted event) {
        events.add(event);
    }

    @EventListener
    void on(BookUpdated event) {
        events.add(event);
    }

    void clear() {
        events.clear();
    }

    List<Record> forBook(String openLibraryKey) {
        return events.stream()
                .filter(event -> switch (event) {
                    case BookPersisted persisted -> persisted.openLibraryKey().equals(openLibraryKey);
                    case BookUpdated updated -> updated.openLibraryKey().equals(openLibraryKey);
                    default -> false;
                })
                .toList();
    }
}
