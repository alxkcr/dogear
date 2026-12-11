package com.alexkuchar.dogear.search;

import co.elastic.clients.elasticsearch.ElasticsearchAsyncClient;
import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.query_dsl.FieldValueFactorModifier;
import co.elastic.clients.elasticsearch._types.query_dsl.FunctionBoostMode;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.ZeroTermsQuery;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.elasticsearch.core.bulk.BulkResponseItem;
import co.elastic.clients.elasticsearch.indices.update_aliases.Action;
import com.alexkuchar.dogear.catalog.Genre;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Predicate;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
@EnableConfigurationProperties(SearchProperties.class)
class BookIndex {

    static final String ALIAS = "books";
    static final String INDEX_PREFIX = ALIAS + "-";
    static final String BUILDING_ALIAS = ALIAS + "-building";

    private static final ClassPathResource DEFINITION = new ClassPathResource("search/books-index.json");

    private final ElasticsearchClient client;
    private final ElasticsearchAsyncClient searchClient;
    private final Duration searchTimeout;

    BookIndex(ElasticsearchClient client, SearchProperties properties) {
        this.client = client;
        this.searchClient = new ElasticsearchAsyncClient(client._transport(), client._transportOptions());
        this.searchTimeout = properties.timeout();
    }

    void create(String index) throws IOException {
        try (var definition = DEFINITION.getInputStream()) {
            client.indices().create(request -> request.index(index).withJson(definition));
        }
        var actions = new ArrayList<Action>();
        for (var previous : indicesBehind(BUILDING_ALIAS)) {
            actions.add(Action.of(action -> action.remove(remove -> remove.index(previous).alias(BUILDING_ALIAS))));
        }
        actions.add(Action.of(action -> action.add(add -> add.index(index).alias(BUILDING_ALIAS))));
        client.indices().updateAliases(request -> request.actions(actions));
    }

    void add(String index, List<BookDocument> documents) throws IOException {
        if (documents.isEmpty()) {
            return;
        }
        var bulk = new BulkRequest.Builder();
        for (var document : documents) {
            bulk.operations(operation -> operation.create(request -> request
                    .index(index)
                    .id(document.id().toString())
                    .document(document)));
        }
        send(index, bulk.build(), item -> item.status() == HttpStatus.CONFLICT.value());
    }

    void put(BookDocument document) throws IOException {
        for (var alias : List.of(ALIAS, BUILDING_ALIAS)) {
            if (indicesBehind(alias).isEmpty()) {
                continue;
            }
            var bulk = new BulkRequest.Builder().requireAlias(true);
            bulk.operations(operation -> operation.index(request -> request
                    .index(alias)
                    .id(document.id().toString())
                    .document(document)));
            send(alias, bulk.build(), item -> false);
        }
    }

    private void send(String target, BulkRequest request, Predicate<BulkResponseItem> tolerated) throws IOException {
        var response = client.bulk(request);
        if (!response.errors()) {
            return;
        }
        var failure = response.items().stream()
                .filter(item -> item.error() != null && !tolerated.test(item))
                .findFirst();
        if (failure.isPresent()) {
            throw new IllegalStateException("Indexing into " + target + " failed: " + failure.get().error().reason());
        }
    }

    void publish(String index) throws IOException {
        client.indices().refresh(request -> request.index(index));
        var actions = new ArrayList<Action>();
        for (var current : indicesBehind(ALIAS)) {
            actions.add(Action.of(action -> action.remove(remove -> remove.index(current).alias(ALIAS))));
        }
        actions.add(Action.of(action -> action.remove(remove -> remove.index(index).alias(BUILDING_ALIAS))));
        actions.add(Action.of(action -> action.add(add -> add.index(index).alias(ALIAS))));
        client.indices().updateAliases(request -> request.actions(actions));
        for (var stale : client.indices().get(request -> request.index(INDEX_PREFIX + "*")).indices().keySet()) {
            if (!stale.equals(index)) {
                delete(stale);
            }
        }
    }

    void discardUnpublished(String index) throws IOException {
        if (!indicesBehind(ALIAS).contains(index)) {
            delete(index);
        }
    }

    private void delete(String index) throws IOException {
        client.indices().delete(request -> request.index(index).ignoreUnavailable(true));
    }

    SearchPage search(String text, Genre genre, String language, int page, int size) throws IOException {
        var filters = new ArrayList<Query>();
        if (genre != null) {
            filters.add(Query.of(q -> q.term(term -> term.field("genres").value(FieldValue.of(genre.name())))));
        }
        if (language != null) {
            filters.add(Query.of(q -> q.term(term -> term.field("languages").value(FieldValue.of(language)))));
        }
        var relevance = text == null || text.isBlank() ? Query.of(q -> q.matchAll(all -> all)) : matching(text);
        var query = Query.of(q -> q.functionScore(score -> score
                .query(inner -> inner.bool(bool -> bool.must(relevance).filter(filters)))
                .functions(function -> function.fieldValueFactor(factor -> factor
                        .field("averageRating")
                        .modifier(FieldValueFactorModifier.Log1p)
                        .missing(0.0)))
                .boostMode(FunctionBoostMode.Sum)));
        try {
            var response = withinTimeout(searchClient.search(request -> request
                    .index(ALIAS)
                    .query(query)
                    .from(page * size)
                    .size(size)
                    .trackTotalHits(total -> total.enabled(true)), BookDocument.class));
            var total = response.hits().total() == null ? 0 : response.hits().total().value();
            return new SearchPage(response.hits().hits().stream().map(hit -> hit.source()).toList(), total);
        } catch (ElasticsearchException exception) {
            if (exception.status() == HttpStatus.NOT_FOUND.value()) {
                return new SearchPage(List.of(), 0);
            }
            throw exception;
        }
    }

    boolean hasRelevantHits(String text, String language) throws IOException {
        var filters = new ArrayList<Query>();
        if (language != null) {
            filters.add(Query.of(q -> q.term(term -> term.field("languages").value(FieldValue.of(language)))));
        }
        var everyWord = new ArrayList<Query>();
        for (var word : text.strip().split("\\s+")) {
            everyWord.add(Query.of(q -> q.bool(bool -> bool
                    .should(should -> should.multiMatch(match -> match
                            .query(word)
                            .fields("title", "authors.name")
                            .fuzziness("AUTO")
                            .zeroTermsQuery(ZeroTermsQuery.All)))
                    .should(should -> should.multiMatch(match -> match
                            .query(word)
                            .fields("title.prefix", "authors.name.prefix")
                            .zeroTermsQuery(ZeroTermsQuery.All)))
                    .minimumShouldMatch("1"))));
        }
        try {
            var response = withinTimeout(searchClient.search(request -> request
                    .index(ALIAS)
                    .query(q -> q.bool(bool -> bool.must(everyWord).filter(filters)))
                    .size(0)
                    .trackTotalHits(total -> total.count(1)), BookDocument.class));
            return response.hits().total() != null && response.hits().total().value() > 0;
        } catch (ElasticsearchException exception) {
            if (exception.status() == HttpStatus.NOT_FOUND.value()) {
                return false;
            }
            throw exception;
        }
    }

    private <T> T withinTimeout(CompletableFuture<T> response) throws IOException {
        try {
            return response.get(searchTimeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException exception) {
            response.cancel(true);
            throw new IOException("Elasticsearch did not answer within " + searchTimeout, exception);
        } catch (InterruptedException exception) {
            response.cancel(true);
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while waiting for Elasticsearch", exception);
        } catch (ExecutionException exception) {
            switch (exception.getCause()) {
                case ElasticsearchException cause -> throw cause;
                case IOException cause -> throw cause;
                case RuntimeException cause -> throw cause;
                default -> throw new IOException(exception.getCause());
            }
        }
    }

    private static Query matching(String text) {
        return Query.of(q -> q.bool(bool -> bool
                .should(should -> should.multiMatch(match -> match
                        .query(text)
                        .fields("title^3", "authors.name^2")
                        .fuzziness("AUTO")))
                .should(should -> should.multiMatch(match -> match
                        .query(text)
                        .fields("title.prefix", "authors.name.prefix")))
                .should(should -> should.match(match -> match
                        .field("authors.name.phonetic")
                        .query(text)
                        .boost(0.5f)))
                .minimumShouldMatch("1")));
    }

    private List<String> indicesBehind(String alias) throws IOException {
        if (!client.indices().existsAlias(request -> request.name(alias)).value()) {
            return List.of();
        }
        return List.copyOf(client.indices().getAlias(request -> request.name(alias)).aliases().keySet());
    }

    record SearchPage(List<BookDocument> documents, long total) {
    }
}
