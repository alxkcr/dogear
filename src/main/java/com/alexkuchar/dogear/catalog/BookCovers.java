package com.alexkuchar.dogear.catalog;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

public interface BookCovers {

    Map<UUID, Cover> byBookId(Collection<UUID> bookIds);

    record Cover(String medium, String large) {
    }
}
