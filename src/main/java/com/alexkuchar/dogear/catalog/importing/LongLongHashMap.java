package com.alexkuchar.dogear.catalog.importing;

final class LongLongHashMap {

    private static final double MAX_LOAD = 0.6;

    private long[] keys;
    private long[] values;
    private int size;

    LongLongHashMap() {
        keys = new long[1 << 16];
        values = new long[1 << 16];
    }

    long get(long key) {
        var slot = slotOf(key);
        return keys[slot] == key ? values[slot] : 0;
    }

    void put(long key, long value) {
        var slot = claim(key);
        values[slot] = value;
    }

    void add(long key, long amount) {
        var slot = claim(key);
        values[slot] += amount;
    }

    long take(long key) {
        var slot = slotOf(key);
        if (keys[slot] != key) {
            return 0;
        }
        var value = values[slot];
        values[slot] = 0;
        return value;
    }

    void forEach(Entry action) {
        for (var i = 0; i < keys.length; i++) {
            if (keys[i] != 0) {
                action.accept(keys[i], values[i]);
            }
        }
    }

    private int claim(long key) {
        if (key <= 0) {
            throw new IllegalArgumentException("Keys must be positive: " + key);
        }
        var slot = slotOf(key);
        if (keys[slot] == key) {
            return slot;
        }
        if (size + 1 > keys.length * MAX_LOAD) {
            grow();
            slot = slotOf(key);
        }
        keys[slot] = key;
        size++;
        return slot;
    }

    private int slotOf(long key) {
        var mask = keys.length - 1;
        var slot = (int) (mix(key) & mask);
        while (keys[slot] != 0 && keys[slot] != key) {
            slot = (slot + 1) & mask;
        }
        return slot;
    }

    private void grow() {
        var oldKeys = keys;
        var oldValues = values;
        keys = new long[oldKeys.length * 2];
        values = new long[oldValues.length * 2];
        for (var i = 0; i < oldKeys.length; i++) {
            if (oldKeys[i] != 0) {
                var slot = slotOf(oldKeys[i]);
                keys[slot] = oldKeys[i];
                values[slot] = oldValues[i];
            }
        }
    }

    private static long mix(long key) {
        var h = key * 0x9E3779B97F4A7C15L;
        return h ^ (h >>> 32);
    }

    @FunctionalInterface
    interface Entry {
        void accept(long key, long value);
    }
}
