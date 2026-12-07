# Shelf

Each user keeps one private shelf of Books. A shelf entry links the user to a Book and gives it a status: `WANT_TO_READ`, `READING`, `READ` or `DID_NOT_FINISH` (ADR 0008). Only the owner can see or change their shelf (ADR 0014). The `tracking` module owns the shelf.

## Endpoints

Every endpoint needs an access token and works only on the caller's own shelf.

| Request | Result |
|---|---|
| `POST /api/v1/me/shelf` with `{"bookId": "…", "status": "WANT_TO_READ"}` | `201` and the new entry |
| `GET /api/v1/me/shelf?status=READ&page=0&size=20` | A page of entries |
| `GET /api/v1/me/shelf/{bookId}` | The entry for this Book |
| `PATCH /api/v1/me/shelf/{bookId}` with `{"status": "READING"}` | `200` and the updated entry |
| `DELETE /api/v1/me/shelf/{bookId}` | `204` |

Entries are addressed by Book ID, because a user has at most one entry per Book.

Each entry has these fields:

- `book`: the Book's ID, title, authors and cover
- `status`
- `addedAt`
- `updatedAt`

The list puts the most recently updated entry first. Its `status` filter is optional: leave it out to get the whole shelf. `page` starts at zero and `size` can be 1–100. Changing an entry to the status it already has does not change `updatedAt`.

## Errors

| Status | Problem `type` | When |
|---|---|---|
| `400` | | An unknown status, a missing field, or a bad page or size |
| `404` | `book-not-found` | Adding a Book that doesn't exist |
| `404` | `shelf-entry-not-found` | Reading, changing or removing a Book that isn't on the caller's shelf, including a Book on someone else's shelf |
| `409` | `book-already-shelved` | Adding a Book that is already on the shelf. Change its status instead. |

Problem types are relative to `https://dogear.alexkuchar.com/problems/`.

## Storage

The `tracking` module owns the `shelf_entries` table. Like the `covers` table, it has no foreign keys into other modules. A unique constraint on `(user_id, book_id)` keeps one entry per user and Book, even when two adds race. Removing a user's entries when the account is deleted will come with the account-deletion event.
