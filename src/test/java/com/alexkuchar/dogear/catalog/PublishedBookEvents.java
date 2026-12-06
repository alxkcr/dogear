package com.alexkuchar.dogear.catalog;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.event.EventListener;

@TestConfiguration(proxyBeanMethods = false)
public class PublishedBookEvents {

    private final List<BookPersisted> events = new CopyOnWriteArrayList<>();

    @EventListener
    void on(BookPersisted event) {
        events.add(event);
    }

    void clear() {
        events.clear();
    }

    List<BookPersisted> forBook(String openLibraryKey) {
        return events.stream().filter(event -> event.openLibraryKey().equals(openLibraryKey)).toList();
    }
}
