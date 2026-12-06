package com.alexkuchar.dogear.catalog.importing;

import java.util.List;

record WorkRecord(
        String key,
        String title,
        String description,
        List<String> subjects,
        List<Long> coverIds,
        List<String> authorKeys,
        Integer firstPublishYear) {

    boolean isComplete() {
        return key != null && title != null;
    }

    WorkRecord withAuthorKeys(List<String> keys) {
        return new WorkRecord(key, title, description, subjects, coverIds, keys, firstPublishYear);
    }
}
