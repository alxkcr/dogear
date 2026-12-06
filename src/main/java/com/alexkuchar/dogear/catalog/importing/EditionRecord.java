package com.alexkuchar.dogear.catalog.importing;

import java.util.List;

record EditionRecord(
        String key,
        List<String> workKeys,
        List<String> isbns,
        String publisher,
        String language,
        String publishDate,
        Integer publishYear,
        Integer pageCount) {

    String isbn13() {
        return isbns.isEmpty() ? null : isbns.getFirst();
    }

    EditionRecord withoutPublishYear() {
        return new EditionRecord(key, workKeys, isbns, publisher, language, publishDate, null, pageCount);
    }
}
