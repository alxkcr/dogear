package com.alexkuchar.dogear.covers;

class CoverFetchFailedException extends RuntimeException {

    CoverFetchFailedException(String message) {
        super(message);
    }

    CoverFetchFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
