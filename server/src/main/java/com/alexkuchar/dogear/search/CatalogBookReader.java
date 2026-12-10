package com.alexkuchar.dogear.search;

import com.alexkuchar.dogear.catalog.CatalogBooks;
import com.alexkuchar.dogear.catalog.CatalogBooks.CatalogBook;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.UUID;
import org.springframework.batch.infrastructure.item.ItemReader;

class CatalogBookReader implements ItemReader<CatalogBook> {

    private final CatalogBooks catalogBooks;
    private final int pageSize;
    private final Queue<CatalogBook> buffer = new ArrayDeque<>();
    private UUID lastId;

    CatalogBookReader(CatalogBooks catalogBooks, int pageSize) {
        this.catalogBooks = catalogBooks;
        this.pageSize = pageSize;
    }

    @Override
    public CatalogBook read() {
        if (buffer.isEmpty()) {
            buffer.addAll(catalogBooks.page(lastId, pageSize));
        }
        var next = buffer.poll();
        if (next != null) {
            lastId = next.id();
        }
        return next;
    }
}
