package com.alexkuchar.dogear.tracking;

import com.alexkuchar.dogear.accounts.UserDeleted;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
class DeletedUserShelf {

    private final ShelfEntryRepository entries;

    DeletedUserShelf(ShelfEntryRepository entries) {
        this.entries = entries;
    }

    @ApplicationModuleListener
    void on(UserDeleted event) {
        entries.deleteByUserId(event.userId());
    }
}
