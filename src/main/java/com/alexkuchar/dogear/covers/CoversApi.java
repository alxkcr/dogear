package com.alexkuchar.dogear.covers;

import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

class CoversApi {

    private final RestClient http;
    private final Throttle throttle;

    CoversApi(RestClient http, Throttle throttle) {
        this.http = http;
        this.throttle = throttle;
    }

    Optional<CoverImages> fetch(long coverId) {
        return image(coverId, CoverSize.MEDIUM)
                .flatMap(medium -> image(coverId, CoverSize.LARGE).map(large -> new CoverImages(medium, large)));
    }

    private Optional<CoverImage> image(long coverId, CoverSize size) {
        throttle.acquire();
        try {
            return http.get()
                    .uri("/b/id/{id}-{size}.jpg?default=false", coverId, size.suffix())
                    .exchange((request, response) -> {
                        if (response.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND)) {
                            return Optional.<CoverImage>empty();
                        }
                        if (!response.getStatusCode().is2xxSuccessful()) {
                            throw new CoverFetchFailedException(
                                    "Covers API answered " + response.getStatusCode() + " for cover " + coverId, null);
                        }
                        var contentType = Optional.ofNullable(response.getHeaders().getContentType())
                                .orElse(MediaType.IMAGE_JPEG);
                        return Optional.of(new CoverImage(response.getBody().readAllBytes(), contentType.toString()));
                    });
        } catch (RestClientException exception) {
            throw new CoverFetchFailedException("Could not fetch cover " + coverId, exception);
        }
    }

    record CoverImages(CoverImage medium, CoverImage large) {
    }

    record CoverImage(byte[] bytes, String contentType) {
    }
}
