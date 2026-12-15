var found = json(http.get(API_URL + "/api/v1/books/search?q=" + encodeURIComponent(QUERY)).body);
var books = (found.content || []).filter(function (book) {
  return book.source === "dogear" && book.title === TITLE;
});

if (books.length === 0) {
  throw new Error("The catalog holds no book titled " + TITLE);
}
output.bookId = books[0].id;
