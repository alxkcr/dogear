package com.alexkuchar.dogear.search;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.query_dsl.FieldValueFactorModifier;
import co.elastic.clients.elasticsearch._types.query_dsl.FunctionBoostMode;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.elasticsearch.indices.update_aliases.Action;
import com.alexkuchar.dogear.catalog.Genre;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
class BookIndex {

    static final String ALIAS = "books";
    static final String INDEX_PREFIX = ALIAS + "-";

    private static final ClassPathResource DEFINITION = new ClassPathResource("search/books-index.json");

    private final ElasticsearchClient client;

    BookIndex(ElasticsearchClient client) {
        this.client = client;
    }

    void create(String index) throws IOException {
        try (var definition = DEFINITION.getInputStream()) {
            client.indices().create(request -> request.index(index).withJson(definition));
        }
    }

    void add(String index, List<BookDocument> documents) throws IOException {
        write(index, documents, true);
    }

    void put(BookDocument document) throws IOException {
        var live = indicesBehindAlias();
        var targets = new ArrayList<String>();
        if (!live.isEmpty()) {
            targets.add(ALIAS);
        }
        for (var index : client.indices().get(request -> request.index(INDEX_PREFIX + "*")).indices().keySet()) {
            if (!live.contains(index)) {
                targets.add(index);
            }
        }
        for (var target : targets) {
            write(target, List.of(document), false);
        }
    }

    private void write(String index, List<BookDocument> documents, boolean keepExisting) throws IOException {
        if (documents.isEmpty()) {
            return;
        }
        var bulk = new BulkRequest.Builder();
        bulk.requireAlias(index.equals(ALIAS));
        for (var document : documents) {
            var id = document.id().toString();
            bulk.operations(operation -> keepExisting
                    ? operation.create(request -> request.index(index).id(id).document(document))
                    : operation.index(request -> request.index(index).id(id).document(document)));
        }
        var response = client.bulk(bulk.build());
        if (response.errors()) {
            var reason = response.items().stream()
                    .filter(item -> item.status() != HttpStatus.CONFLICT.value() || !keepExisting)
                    .map(item -> item.error())
                    .filter(Objects::nonNull)
                    .map(error -> error.reason())
                    .findFirst();
            if (reason.isPresent()) {
                throw new IllegalStateException("Indexing into " + index + " failed: " + reason.get());
            }
        }
    }

    void publish(String index) throws IOException {
        client.indices().refresh(request -> request.index(index));
        var actions = new ArrayList<Action>();
        for (var current : indicesBehindAlias()) {
            actions.add(Action.of(action -> action.remove(remove -> remove.index(current).alias(ALIAS))));
        }
        actions.add(Action.of(action -> action.add(add -> add.index(index).alias(ALIAS))));
        client.indices().updateAliases(request -> request.actions(actions));
        for (var stale : client.indices().get(request -> request.index(INDEX_PREFIX + "*")).indices().keySet()) {
            if (!stale.equals(index)) {
                delete(stale);
            }
        }
    }

    void discardUnpublished(String index) throws IOException {
        if (!indicesBehindAlias().contains(index)) {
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
            var response = client.search(request -> request
                    .index(ALIAS)
                    .query(query)
                    .from(page * size)
                    .size(size)
                    .trackTotalHits(total -> total.enabled(true)), BookDocument.class);
            var total = response.hits().total() == null ? 0 : response.hits().total().value();
            return new SearchPage(response.hits().hits().stream().map(hit -> hit.source()).toList(), total);
        } catch (ElasticsearchException exception) {
            if (exception.status() == HttpStatus.NOT_FOUND.value()) {
                return new SearchPage(List.of(), 0);
            }
            throw exception;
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

    private List<String> indicesBehindAlias() throws IOException {
        if (!client.indices().existsAlias(request -> request.name(ALIAS)).value()) {
            return List.of();
        }
        return List.copyOf(client.indices().getAlias(request -> request.name(ALIAS)).aliases().keySet());
    }

    record SearchPage(List<BookDocument> documents, long total) {
    }
}
