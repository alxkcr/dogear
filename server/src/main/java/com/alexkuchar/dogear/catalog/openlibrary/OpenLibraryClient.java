package com.alexkuchar.dogear.catalog.openlibrary;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.net.URI;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriBuilder;
import tools.jackson.databind.JsonNode;

public class OpenLibraryClient {

    private static final String SEARCH_FIELDS = "key,title,author_name,first_publish_year,language";

    private final RestClient http;
    private final CircuitBreaker circuitBreaker;

    OpenLibraryClient(RestClient http, CircuitBreaker circuitBreaker) {
        this.http = http;
        this.circuitBreaker = circuitBreaker;
    }

    public Optional<JsonNode> editionByIsbn(String isbn13) {
        return byKey("/isbn/" + isbn13);
    }

    public Optional<JsonNode> byKey(String key) {
        return fetch(uri -> uri.path(key + ".json").build());
    }

    public Optional<JsonNode> search(String text, String language, int limit) {
        return fetch(uri -> uri.path("/search.json")
                .queryParam("q", text)
                .queryParamIfPresent("language", Optional.ofNullable(language))
                .queryParam("fields", SEARCH_FIELDS)
                .queryParam("limit", limit)
                .build());
    }

    private Optional<JsonNode> fetch(Function<UriBuilder, URI> uri) {
        try {
            return circuitBreaker.executeSupplier(() -> http.get().uri(uri)
                    .exchange((request, response) -> {
                        if (response.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND)) {
                            return Optional.<JsonNode>empty();
                        }
                        if (!response.getStatusCode().is2xxSuccessful()) {
                            throw new RestClientException("Open Library answered " + response.getStatusCode());
                        }
                        return Optional.ofNullable(response.bodyTo(JsonNode.class));
                    }));
        } catch (CallNotPermittedException | RestClientException | HttpMessageNotReadableException exception) {
            throw new OpenLibraryUnavailableException(exception);
        }
    }
}
