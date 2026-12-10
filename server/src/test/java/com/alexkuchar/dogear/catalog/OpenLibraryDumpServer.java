package com.alexkuchar.dogear.catalog;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.http.Fault;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.DynamicPropertyRegistrar;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

@TestConfiguration(proxyBeanMethods = false)
public class OpenLibraryDumpServer {

    static final String WORKS = "ol_dump_works_latest.txt.gz";
    static final String EDITIONS = "ol_dump_editions_latest.txt.gz";
    static final List<String> DUMPS = List.of(
            "ol_dump_reading-log_latest.txt.gz",
            "ol_dump_ratings_latest.txt.gz",
            "ol_dump_redirects_latest.txt.gz",
            WORKS,
            "ol_dump_authors_latest.txt.gz",
            EDITIONS);

    public static final String SEARCH = "/search.json";

    private static final String ARCHIVE_ITEM = "/items/ol_dump_fixture/";
    public static final WireMockServer SERVER = startServer();

    private static WireMockServer startServer() {
        var server = new WireMockServer(options().dynamicPort());
        server.start();
        serveAllDumps(server);
        return server;
    }

    static void serveAllDumps(WireMockServer server) {
        server.resetAll();
        for (var dump : DUMPS) {
            serve(server, dump);
        }
        server.stubFor(get(urlPathEqualTo(SEARCH)).willReturn(aResponse().withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"numFound\": 0, \"start\": 0, \"docs\": []}")));
    }

    public static void restore() {
        serveAllDumps(SERVER);
    }

    public static void serveSearch(String fixture) {
        serveRecord(SEARCH, fixture);
    }

    static void serve(WireMockServer server, String dump) {
        server.stubFor(get(urlPathEqualTo("/data/" + dump))
                .willReturn(aResponse().withStatus(302).withHeader("Location", ARCHIVE_ITEM + dump)));
        server.stubFor(get(urlPathEqualTo(ARCHIVE_ITEM + dump))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/gzip")
                        .withBody(fixture("openlibrary/data/" + dump))));
    }

    static void breakDownload(WireMockServer server, String dump) {
        server.stubFor(get(urlPathEqualTo(ARCHIVE_ITEM + dump))
                .willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));
    }

    static void delayDownload(WireMockServer server, String dump, int millis) {
        server.stubFor(get(urlPathEqualTo(ARCHIVE_ITEM + dump))
                .willReturn(aResponse().withStatus(200).withFixedDelay(millis)
                        .withBody(fixture("openlibrary/data/" + dump))));
    }

    public static void serveRecord(String path, String fixture) {
        SERVER.stubFor(get(urlPathEqualTo(path)).willReturn(aResponse().withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody(fixture("openlibrary/api/" + fixture))));
    }

    public static void serveIsbn(String isbn13, String editionKey) {
        SERVER.stubFor(get(urlPathEqualTo("/isbn/" + isbn13 + ".json"))
                .willReturn(aResponse().withStatus(302).withHeader("Location", editionKey + ".json")));
    }

    static int downloads(WireMockServer server, String dump) {
        return server.countRequestsMatching(getRequestedFor(urlPathEqualTo(ARCHIVE_ITEM + dump)).build())
                .getCount();
    }

    static List<String> userAgents(WireMockServer server) {
        return server.getAllServeEvents().stream()
                .map(event -> event.getRequest().getHeader("User-Agent"))
                .distinct()
                .toList();
    }

    private static byte[] fixture(String path) {
        try (var in = new ClassPathResource(path).getInputStream()) {
            return in.readAllBytes();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @Bean
    DynamicPropertyRegistrar openLibraryDumpProperties() {
        return registry -> {
            registry.add("dogear.catalog.import.dump-base-url", () -> SERVER.baseUrl() + "/data/");
            registry.add("dogear.open-library.base-url", SERVER::baseUrl);
        };
    }
}
