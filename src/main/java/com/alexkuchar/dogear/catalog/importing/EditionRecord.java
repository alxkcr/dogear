package com.alexkuchar.dogear.catalog.importing;

import java.util.List;

record EditionRecord(
        String key,
        List<String> workKeys,
        String isbn13,
        String publisher,
        String language,
        String publishDate,
        Integer publishYear,
        Integer pageCount) {

    EditionRecord withoutPublishYear() {
        return new EditionRecord(key, workKeys, isbn13, publisher, language, publishDate, null, pageCount);
    }
}
