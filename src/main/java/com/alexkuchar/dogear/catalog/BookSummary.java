package com.alexkuchar.dogear.catalog;

import com.alexkuchar.dogear.catalog.BookAuthors.AuthorSummary;
import com.alexkuchar.dogear.catalog.BookCovers.Cover;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;

record BookSummary(UUID id, String title, List<AuthorSummary> authors, Integer firstPublishYear,
        List<Genre> genres, Cover cover) {

    static final Sort BY_TITLE = Sort.by("title", "id");

    static PagedModel<BookSummary> pageOf(Page<Book> books, BookAuthors bookAuthors, BookCovers bookCovers) {
        var authors = bookAuthors.byBookId(books.getContent());
        var covers = bookCovers.byBookId(books.getContent().stream().map(Book::id).toList());
        return new PagedModel<>(books.map(book -> new BookSummary(book.id(), book.title(), authors.get(book.id()),
                book.firstPublishYear(), book.sortedGenres(), covers.get(book.id()))));
    }
}
