package com.alexkuchar.dogear.catalog.importing;

import java.util.ArrayList;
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

    EditionRecord withIsbn(String isbn13) {
        if (isbns.contains(isbn13)) {
            return this;
        }
        var withIsbn = new ArrayList<>(isbns);
        withIsbn.add(isbn13);
        return new EditionRecord(key, workKeys, withIsbn, publisher, language, publishDate, publishYear, pageCount);
    }

    EditionRecord withoutPublishYear() {
        return new EditionRecord(key, workKeys, isbns, publisher, language, publishDate, null, pageCount);
    }
}
