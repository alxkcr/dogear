package com.alexkuchar.dogear.catalog;

import com.alexkuchar.dogear.catalog.BookAuthors.AuthorSummary;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;

record BookSummary(UUID id, String title, List<AuthorSummary> authors, Integer firstPublishYear,
        List<Genre> genres) {

    static final Sort BY_TITLE = Sort.by("title", "id");

    static PagedModel<BookSummary> pageOf(Page<Book> books, BookAuthors bookAuthors) {
        var authors = bookAuthors.byBookId(books.getContent());
        return new PagedModel<>(books.map(book -> new BookSummary(book.id(), book.title(), authors.get(book.id()),
                book.firstPublishYear(), book.sortedGenres())));
    }
}
