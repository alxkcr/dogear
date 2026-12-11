package com.alexkuchar.dogear.catalog;

import com.alexkuchar.dogear.catalog.CachedBooks.BookDetails;
import com.alexkuchar.dogear.catalog.CachedBooks.IsbnEdition;
import com.alexkuchar.dogear.catalog.OpenLibrarySearchResults.Hits;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import org.springframework.validation.annotation.Validated;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(CatalogCaches.Properties.class)
class CatalogCaches {

    static final String BOOKS = "books";
    static final String ISBNS = "isbns";
    static final String OPEN_LIBRARY_SEARCH = "open-library-search";

    @Bean
    RedisCacheManagerBuilderCustomizer catalogCacheConfigurations(Properties properties) {
        return builder -> builder
                .withCacheConfiguration(BOOKS, configuration(BookDetails.class, properties.books()))
                .withCacheConfiguration(ISBNS, configuration(IsbnEdition.class, properties.books()))
                .withCacheConfiguration(OPEN_LIBRARY_SEARCH,
                        configuration(Hits.class, properties.openLibrarySearch()));
    }

    private static RedisCacheConfiguration configuration(Class<?> type, Duration timeToLive) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(timeToLive)
                .disableCachingNullValues()
                .serializeValuesWith(SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(type)));
    }

    @Validated
    @ConfigurationProperties("dogear.cache.time-to-live")
    record Properties(
            @DefaultValue("1h") @NotNull Duration books,
            @DefaultValue("10m") @NotNull Duration openLibrarySearch) {
    }
}
