package com.alexkuchar.dogear.catalog.importing;

import java.io.BufferedReader;
import java.util.function.Function;
import java.util.function.Supplier;
import org.springframework.batch.infrastructure.item.support.AbstractItemCountingItemStreamItemReader;

class DumpReader<T> extends AbstractItemCountingItemStreamItemReader<T> {

    private final DumpSource source;
    private final String fileName;
    private final Supplier<Function<String, T>> matcherFactory;
    private BufferedReader lines;
    private Function<String, T> matcher;

    DumpReader(String name, DumpSource source, String fileName, Supplier<Function<String, T>> matcherFactory) {
        this.source = source;
        this.fileName = fileName;
        this.matcherFactory = matcherFactory;
        setName(name);
    }

    @Override
    protected void doOpen() {
        matcher = matcherFactory.get();
        lines = source.open(fileName);
    }

    @Override
    protected T doRead() throws Exception {
        String line;
        while ((line = lines.readLine()) != null) {
            var match = matcher.apply(line);
            if (match != null) {
                return match;
            }
        }
        return null;
    }

    @Override
    protected void doClose() throws Exception {
        if (lines != null) {
            lines.close();
            lines = null;
        }
    }
}
