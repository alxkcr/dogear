package com.alexkuchar.dogear.covers;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

@TestConfiguration(proxyBeanMethods = false)
public class CoversApiServer {

    static final WireMockServer SERVER = startServer();

    private static WireMockServer startServer() {
        var server = new WireMockServer(options().dynamicPort());
        server.start();
        reset(server);
        return server;
    }

    static void reset(WireMockServer server) {
        server.resetAll();
        server.stubFor(get(urlPathMatching("/b/id/.*")).atPriority(10).willReturn(aResponse().withStatus(404)));
    }

    public static void serveCover(long coverId) {
        for (var size : List.of("M", "L")) {
            SERVER.stubFor(get(urlPathEqualTo(path(coverId, size)))
                    .willReturn(aResponse().withStatus(200)
                            .withHeader("Content-Type", "image/jpeg")
                            .withBody(image(coverId, size))));
        }
    }

    public static byte[] image(long coverId, String size) {
        return ("jpeg " + coverId + "-" + size).getBytes(StandardCharsets.UTF_8);
    }

    static String path(long coverId, String size) {
        return "/b/id/" + coverId + "-" + size + ".jpg";
    }

    static List<ServeEvent> coverRequests() {
        return SERVER.getAllServeEvents().stream()
                .filter(event -> event.getRequest().getUrl().startsWith("/b/id/"))
                .sorted(Comparator.comparing(event -> event.getRequest().getLoggedDate()))
                .toList();
    }

    static List<String> requestedPaths() {
        return coverRequests().stream().map(CoversApiServer::requestedPath).toList();
    }

    static List<String> requestedPaths(Collection<Long> coverIds) {
        return requestsFor(coverIds).stream().map(CoversApiServer::requestedPath).toList();
    }

    static List<Instant> requestTimes(Collection<Long> coverIds) {
        return requestsFor(coverIds).stream().map(event -> event.getRequest().getLoggedDate().toInstant()).toList();
    }

    private static List<ServeEvent> requestsFor(Collection<Long> coverIds) {
        var paths = coverIds.stream()
                .flatMap(coverId -> List.of(path(coverId, "M"), path(coverId, "L")).stream())
                .collect(Collectors.toSet());
        return coverRequests().stream().filter(event -> paths.contains(requestedPath(event))).toList();
    }

    private static String requestedPath(ServeEvent event) {
        return event.getRequest().getUrl().replaceAll("\\?.*", "");
    }

    static List<String> userAgents() {
        return coverRequests().stream().map(event -> event.getRequest().getHeader("User-Agent")).distinct().toList();
    }

    @Bean
    DynamicPropertyRegistrar coversApiProperties() {
        return registry -> registry.add("dogear.covers.source-base-url", SERVER::baseUrl);
    }
}
