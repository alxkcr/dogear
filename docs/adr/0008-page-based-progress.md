# 0008 – Page-based reading progress in sessions

**Status:** Accepted · 2026-12-05

## Decision
- A **shelf entry** (user × work) has a status: `WANT_TO_READ`, `READING`, `READ` or `DID_NOT_FINISH`.
- Each read-through is a **reading session** with start and end dates, so re-reads keep their own history.
- Progress is **pages only**. A session has a total page count, taken from the chosen edition or entered by the user, and always overridable. Updates record `currentPage` as append-only progress entries; percentages are derived, never stored.
- `GET /api/v1/me/reading` returns the currently-reading list ordered by last activity, with cover, title, author, `page / total`, percentage and last read time. It is the mobile app's launch screen in one call.

## Consequences
The append-only log enables reading stats (pages per week, books per year) without schema changes.
