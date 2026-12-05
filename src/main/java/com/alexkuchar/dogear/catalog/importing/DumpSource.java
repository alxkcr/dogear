package com.alexkuchar.dogear.catalog.importing;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;
import org.springframework.stereotype.Component;

@Component
class DumpSource {

    static final String READING_LOG = "ol_dump_reading-log_latest.txt.gz";
    static final String RATINGS = "ol_dump_ratings_latest.txt.gz";
    static final String REDIRECTS = "ol_dump_redirects_latest.txt.gz";
    static final String WORKS = "ol_dump_works_latest.txt.gz";
    static final String EDITIONS = "ol_dump_editions_latest.txt.gz";
    static final String AUTHORS = "ol_dump_authors_latest.txt.gz";

    private static final int BUFFER_SIZE = 1 << 16;

    private final CatalogImportProperties properties;
    private final HttpClient client;

    DumpSource(CatalogImportProperties properties) {
        this.properties = properties;
        this.client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(properties.connectTimeout())
                .build();
    }

    BufferedReader open(String fileName) {
        var uri = properties.dumpUrl(fileName);
        var request = HttpRequest.newBuilder(uri)
                .header("User-Agent", properties.userAgent())
                .GET()
                .build();
        try {
            var response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != 200) {
                response.body().close();
                throw new IOException("GET " + uri + " returned " + response.statusCode());
            }
            var gzip = new GZIPInputStream(response.body(), BUFFER_SIZE);
            return new BufferedReader(new InputStreamReader(gzip, StandardCharsets.UTF_8), BUFFER_SIZE);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not open dump " + uri, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while opening dump " + uri, exception);
        }
    }
}
