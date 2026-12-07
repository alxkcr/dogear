package com.alexkuchar.dogear.tracking;

import java.util.EnumSet;
import java.util.Set;

public enum ShelfStatus {
    WANT_TO_READ,
    READING,
    READ,
    DID_NOT_FINISH;

    public static final Set<ShelfStatus> STARTED = EnumSet.of(READING, READ, DID_NOT_FINISH);
}
