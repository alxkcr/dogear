# Public profiles

Profiles are private by default. A user with a verified email can make theirs public with `PATCH /api/v1/me` and `{"visibility": "PUBLIC"}`. A public profile shows the display name, the shelves, the reviews and the books read per year, but never reading sessions, page progress or the email address (ADR 0014).

## Endpoint

The endpoint is open to guests, so the website's share pages (`usedogear.com/u/{userId}`) and the app can show a shared profile without signing in.

| Request | Result |
|---|---|
| `GET /api/v1/profiles/{userId}` | The user's public profile |

The `userId` is the `sub` claim of the user's access token, and `id` in `GET /api/v1/me`.

The profile has these fields:

- `displayName`
- `shelves`: one list per status (`WANT_TO_READ`, `READING`, `READ`, `DID_NOT_FINISH`), each entry with its `book` (`id`, `title`, `authors`, `cover`), `addedAt` and `updatedAt`, most recently updated first. Every status is present, empty or not.
- `reviews`: the user's reviews, newest first, without hidden ones. Each has `id`, `bookId`, `rating`, `text`, `spoiler`, `createdAt` and `updatedAt`.
- `booksReadPerYear`: `year` and `booksRead`, oldest year first, from the first year with a finished Book through the current year. Years without finished Books show `0`, so a profile with nothing read shows the current year at `0`.

A Book counts as read in the year it was moved to `READ`, in UTC, the zone of the application `Clock`. A Book counts once, so a re-read moves it to the year it was last finished.

## Errors

| Status | Problem `type` | When |
|---|---|---|
| `404` | `profile-not-found` | The user doesn't exist or their profile is private. Both cases give the same response. |

Problem types are relative to `https://api.usedogear.com/problems/`.

## Design

Every request reads the visibility from the `users` table and nothing is cached, so switching back to `PRIVATE` hides the profile on the next request.

The `reviews` module owns the endpoint because it is the only module that already depends on both `accounts` and `tracking` (ADR 0001 fixes the module list and Modulith forbids cycles). It reads the display name through `UserAccounts.publicDisplayName`, which is empty unless the profile is public, and the shelves and yearly counts through the tracking module's `UserShelves`. Neither API exposes sessions or progress.
