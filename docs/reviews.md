# Reviews

A user can review a Book with a 1–5 rating, optional text and a spoiler flag. Each user has at most one review per Book and can change or delete it. Reviewing needs a verified email and a Book the user has started: it must be on their shelf as `READING`, `READ` or `DID_NOT_FINISH` (ADR 0014). The `reviews` module owns reviews.

## Endpoints

Every endpoint needs an access token.

| Request | Result |
|---|---|
| `POST /api/v1/books/{bookId}/reviews` with `{"rating": 4, "text": "…", "spoiler": false}` | `201` and the new review |
| `GET /api/v1/books/{bookId}/reviews?page=0&size=20` | A page of the Book's reviews |
| `GET /api/v1/me/reviews/{bookId}` | The caller's review of this Book |
| `PUT /api/v1/me/reviews/{bookId}` with the same body as `POST` | `200` and the updated review |
| `DELETE /api/v1/me/reviews/{bookId}` | `204` |

The caller's own review is addressed by Book ID, because a user has at most one review per Book. `rating` is required. `text` is optional, up to 10,000 characters, and blank text is stored as no text. `spoiler` defaults to `false`.

Each review has these fields:

- `id`
- `bookId`
- `reviewer`: the reviewer's `displayName`
- `rating`
- `text`
- `spoiler`
- `createdAt`
- `updatedAt`

The Book's list puts the newest review first and leaves out hidden reviews. `page` starts at zero and `size` can be 1–100. Updating a review checks the email and shelf rules again.

## Errors

| Status | Problem `type` | When |
|---|---|---|
| `400` | | A missing or out-of-range rating, text that is too long, or a bad page or size |
| `403` | `email-not-verified` | Posting or updating without a verified email |
| `404` | `book-not-found` | A Book that doesn't exist |
| `404` | `review-not-found` | Reading, updating or deleting a review the caller hasn't written |
| `409` | `book-not-started` | Posting or updating a review of a Book that isn't on the caller's shelf as `READING`, `READ` or `DID_NOT_FINISH` |
| `409` | `review-already-exists` | Posting a second review of the same Book. Update the existing one instead. |

Problem types are relative to `https://dogear.alexkuchar.com/problems/`.

## Average rating

Every Book has an `averageRating` (two decimals, `null` without reviews) and a `reviewCount`. Book responses and search results show both. Hidden reviews don't count.

Posting, updating or deleting a review publishes `ReviewPosted`, `ReviewEdited` or `ReviewDeleted`. A listener in the `reviews` module recomputes the Book's average and count from the `reviews` table and hands them to the catalog's `BookRatings`, which stores them on the Book and publishes `BookUpdated` when they change. The search index then picks up the new values like any other Book change (see [Search](search.md)).

The index mapping is strict and gained a `reviewCount` field. After deploying this change, run a reindex (`POST /api/v1/admin/search-reindex`); until then, live index updates fail and stay queued for retry.

The listener runs through the Spring Modulith event publication registry, so an update survives a crash and is retried. It recomputes from the table instead of adding deltas, and it takes a per-Book advisory lock, so retries and concurrent reviews can't leave the numbers wrong. The numbers lag the review by the time the listener takes, usually well under a second.

## Storage

The `reviews` table has no foreign keys into other modules. A unique constraint on `(user_id, book_id)` keeps one review per user and Book, even when two posts race. A partial index on `(book_id, created_at DESC, id)` for reviews that aren't hidden serves the Book's list. The `hidden` flag is for moderation, which will come with its own ticket; hiding a review today changes the average only at the Book's next review event.
