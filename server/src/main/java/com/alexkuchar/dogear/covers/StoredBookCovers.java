package com.alexkuchar.dogear.covers;

import com.alexkuchar.dogear.catalog.BookCovers;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class StoredBookCovers implements BookCovers {

    private final CoverRecords records;
    private final CoversProperties properties;

    StoredBookCovers(CoverRecords records, CoversProperties properties) {
        this.records = records;
        this.properties = properties;
    }

    @Override
    public Map<UUID, Cover> byBookId(Collection<UUID> bookIds) {
        var covers = new HashMap<UUID, Cover>();
        records.storedCoverIds(bookIds).forEach((bookId, coverId) -> covers.put(bookId, new Cover(
                properties.publicUrl(CoverSize.MEDIUM.key(coverId)),
                properties.publicUrl(CoverSize.LARGE.key(coverId)))));
        return covers;
    }
}
