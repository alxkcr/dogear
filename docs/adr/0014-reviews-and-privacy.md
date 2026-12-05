# 0014 – Reviews, moderation and privacy

**Status:** Accepted · 2026-12-05

## Decision
- **Reviews:** a 1–5 integer rating, optional text and a spoiler flag. One review per user per work, editable and deletable. Allowed only for works the user has started (`READING`, `READ` or `DID_NOT_FINISH`) and only with a verified email.
- **Aggregates:** each work stores `averageRating` and `reviewCount`, updated through review events.
- **Moderation:** users report reviews with a reason. Three distinct reports auto-hide a review until an admin acts. Admins see a reported-review queue and can remove reviews.
- **Privacy:** reviews are public. Shelves and progress are private by default. A user with a verified email can make their profile public, which shows display name, shelves, reviews and yearly stats, but never sessions or page progress.
