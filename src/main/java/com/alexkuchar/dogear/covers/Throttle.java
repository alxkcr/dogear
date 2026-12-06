package com.alexkuchar.dogear.covers;

import java.time.Duration;
import java.util.concurrent.locks.ReentrantLock;

class Throttle {

    private final long intervalNanos;
    private final ReentrantLock lock = new ReentrantLock(true);
    private long nextSlot = System.nanoTime();

    Throttle(Duration interval) {
        this.intervalNanos = interval.toNanos();
    }

    void acquire() {
        lock.lock();
        try {
            var wait = nextSlot - System.nanoTime();
            if (wait > 0) {
                Thread.sleep(Duration.ofNanos(wait));
            }
            nextSlot = System.nanoTime() + intervalNanos;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new CoverFetchFailedException("Interrupted while waiting to fetch a cover.", exception);
        } finally {
            lock.unlock();
        }
    }
}
