package com.alexkuchar.dogear.catalog.openlibrary;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

public class OpenLibraryClient {

    private final RestClient http;
    private final CircuitBreaker circuitBreaker;

    OpenLibraryClient(RestClient http, CircuitBreaker circuitBreaker) {
        this.http = http;
        this.circuitBreaker = circuitBreaker;
    }

    public Optional<JsonNode> editionByIsbn(String isbn13) {
        return record("/isbn/" + isbn13);
    }

    public Optional<JsonNode> record(String key) {
        try {
            return circuitBreaker.executeSupplier(() -> fetch(key + ".json"));
        } catch (CallNotPermittedException | RestClientException | HttpMessageNotReadableException exception) {
            throw new OpenLibraryUnavailableException(exception);
        }
    }

    private Optional<JsonNode> fetch(String path) {
        return http.get().uri(path)
                .exchange((request, response) -> {
                    if (response.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND)) {
                        return Optional.empty();
                    }
                    if (!response.getStatusCode().is2xxSuccessful()) {
                        throw new RestClientException("Open Library answered " + response.getStatusCode());
                    }
                    return Optional.ofNullable(response.bodyTo(JsonNode.class));
                });
    }
}
