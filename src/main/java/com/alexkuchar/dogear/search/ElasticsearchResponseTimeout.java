package com.alexkuchar.dogear.search;

import co.elastic.clients.transport.rest5_client.low_level.Rest5ClientBuilder;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.core5.util.Timeout;
import org.springframework.boot.elasticsearch.autoconfigure.ElasticsearchProperties;
import org.springframework.boot.elasticsearch.autoconfigure.Rest5ClientBuilderCustomizer;
import org.springframework.stereotype.Component;

@Component
class ElasticsearchResponseTimeout implements Rest5ClientBuilderCustomizer {

    private final ElasticsearchProperties properties;

    ElasticsearchResponseTimeout(ElasticsearchProperties properties) {
        this.properties = properties;
    }

    @Override
    public void customize(Rest5ClientBuilder builder) {
    }

    @Override
    public void customize(RequestConfig.Builder builder) {
        builder.setResponseTimeout(Timeout.of(properties.getSocketTimeout()));
    }
}
