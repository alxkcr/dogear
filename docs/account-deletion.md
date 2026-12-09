# Account deletion

`DELETE /api/v1/me` permanently deletes the signed-in user and all their data (GDPR Art. 17, ADR 0007). It answers 204; there is no soft delete and no grace period.

## What happens

Each module deletes the data it owns. Accounts deletes the user and publishes `UserDeleted` in the same transaction; the other modules react to it through the event outbox, so a failed listener is retried.

| Module | Deletes |
|---|---|
| Accounts | The user, favorite genres, linked identities, refresh tokens, verification and reset links (database cascade from `users`) |
| Tracking | Shelf entries, and with them reading sessions and progress history |
| Reviews | The user's reviews with the reports filed against them, and the reports the user filed against other reviews |

Every deleted review publishes `ReviewDeleted`, which recomputes the book's average rating and review count, just like a review the author deletes. A review hidden by three reports stays hidden when one of the reporters deletes their account; an admin can restore it from the moderation queue.

Apple refresh tokens of the user's linked Apple identities are revoked at Apple's revoke endpoint after the commit, through the outbox like any other discarded Apple token ([Social login](social-login.md)).

## Access tokens

Access tokens are only accepted while their account exists, so a deleted account's access tokens stop working at once instead of after their 15 minutes. Refresh tokens are deleted with the account. This costs one primary-key lookup per authenticated request. A request that passed this check just before the deletion committed can still write a shelf entry or review after the listeners ran; modules keep no foreign keys to `users` (ADR 0001), so such a row would stay behind.

The email address is free again right after deletion.

## Tests

`AccountDeletionApiTest` covers sign-in, tokens and Apple revocation (asserted against WireMock); `DeletedAccountDataApiTest` covers shelf, sessions, reviews, reports and the recomputed rating.
