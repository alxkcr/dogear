# Shelf

Each user keeps one private shelf of Books. A shelf entry links the user to a Book and gives it a status: `WANT_TO_READ`, `READING`, `READ` or `DID_NOT_FINISH` (ADR 0008). Only the owner can see or change their shelf (ADR 0014). The `tracking` module owns the shelf.

## Endpoints

Every endpoint needs an access token and works only on the caller's own shelf.

| Request | Result |
|---|---|
| `POST /api/v1/me/shelf` with `{"bookId": "…", "status": "WANT_TO_READ"}` | `201` and the new entry |
| `GET /api/v1/me/shelf?status=READ&page=0&size=20` | A page of entries |
| `GET /api/v1/me/shelf/{bookId}` | The entry for this Book |
| `PATCH /api/v1/me/shelf/{bookId}` with `{"status": "READING", "totalPages": 412}` | `200` and the updated entry |
| `DELETE /api/v1/me/shelf/{bookId}` | `204` |

Entries are addressed by Book ID, because a user has at most one entry per Book.

Each entry has these fields:

- `book`: the Book's ID, title, authors and cover
- `status`
- `addedAt`
- `updatedAt`

Adding or changing an entry to `READING` also accepts `editionId` and `totalPages`, which open a [reading session](#reading-sessions). Other statuses ignore them.

The list puts the most recently updated entry first. Its `status` filter is optional: leave it out to get the whole shelf. `page` starts at zero and `size` can be 1–100. Changing an entry to the status it already has does not change `updatedAt`.

## Reading sessions

Each read-through of a Book is a reading session, so re-reads keep their own history (ADR 0008). The shelf status drives sessions:

- Moving to `READING` opens a session that starts now. An entry has at most one open session, so staying in `READING` keeps it.
- Moving from `READING` to `READ` closes the session as `FINISHED`. Moving to `DID_NOT_FINISH` or back to `WANT_TO_READ` closes it as `ABANDONED`. Either way the session gets an end date.
- Moving to `READING` again later opens a new session: a re-read.
- Removing the shelf entry deletes its sessions and their progress.

A session needs a total page count. Pass `editionId` to read a particular Edition of the Book, and the total defaults to that Edition's page count. Pass `totalPages` to enter or override it. Starting with neither, or with an Edition that has no page count, is rejected.

| Request | Result |
|---|---|
| `GET /api/v1/me/shelf/{bookId}/sessions?page=0&size=20` | A page of sessions, most recently started first |
| `PATCH /api/v1/me/shelf/{bookId}/sessions/{sessionId}` with `{"editionId": "…", "totalPages": 734}` | `200` and the updated session |
| `POST /api/v1/me/shelf/{bookId}/progress` with `{"currentPage": 103}` | `201` and the open session with its new progress |
| `GET /api/v1/me/shelf/{bookId}/sessions/{sessionId}/progress?page=0&size=20` | A page of progress updates, newest first |

Changing a session's page count works like starting one: the total comes from `totalPages`, or else from the Edition. The `editionId` is replaced, so leaving it out clears it.

Progress is recorded on the open session. Every update is kept as a new progress entry with its page and time; nothing is overwritten. The current page must be between 0 and the total pages, and a session's total cannot drop below its current page.

Each session has these fields:

- `id`
- `editionId`, or `null`
- `totalPages`
- `currentPage`: the latest progress update, or `0` before the first one
- `percentage`: `currentPage` as a whole percentage of `totalPages`, rounded down. It is derived on every read and never stored.
- `outcome`: `IN_PROGRESS`, `FINISHED` or `ABANDONED`
- `startedAt`
- `endedAt`, or `null` while in progress
- `lastReadAt`: the time of the latest progress update, or `null`

## Currently reading

`GET /api/v1/me/reading` is the mobile launch screen in one call (ADR 0008). It returns a plain JSON array with one item per open session, or `[]` when nothing is being read. Items are ordered by most recent activity: `lastReadAt`, or `startedAt` before the first progress update. Each item has:

- `bookId`, `title` and `authors` (each with `id` and `name`)
- `coverUrl`: the medium cover, or `null` without a stored cover
- `currentPage`, `totalPages` and `percentage`, as on the session
- `lastReadAt`, or `null`, and `startedAt`

The list is not paged: a reader has at most one open session per Book and only a handful of Books open at once.

## Errors

| Status | Problem `type` | When |
|---|---|---|
| `400` | | An unknown status, a missing field, a bad page or size, a negative `currentPage`, or a `totalPages` below 1 |
| `404` | `book-not-found` | Adding a Book that doesn't exist |
| `404` | `shelf-entry-not-found` | Reading, changing or removing a Book that isn't on the caller's shelf, including a Book on someone else's shelf. Also for its sessions and progress. |
| `404` | `edition-not-found` | An `editionId` that is not an Edition of this Book |
| `404` | `reading-session-not-found` | A session ID that does not belong to this shelf entry |
| `409` | `book-already-shelved` | Adding a Book that is already on the shelf. Change its status instead. |
| `409` | `no-open-session` | Recording progress on a Book that is not `READING` |
| `422` | `total-pages-required` | Starting or changing a session without any known total pages |
| `422` | `page-beyond-total` | A `currentPage` above the session's total pages, or a total below the current page |

Problem types are relative to `https://dogear.alexkuchar.com/problems/`.

## Storage

The `tracking` module owns the `shelf_entries`, `reading_sessions` and `progress_entries` tables. Like the `covers` table, it has no foreign keys into other modules. A unique constraint on `(user_id, book_id)` keeps one entry per user and Book, even when two adds race. A partial unique index keeps one open session per entry, and status changes and progress lock the entry row. Sessions and progress entries cascade on delete from their shelf entry. A session keeps its `edition_id` without a foreign key, and its own `total_pages`, so a catalog re-import cannot change past progress. Removing a user's entries when the account is deleted will come with the account-deletion event.
