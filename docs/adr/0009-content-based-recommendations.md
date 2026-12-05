# 0009 – Content-based recommendations

**Status:** Accepted · 2026-12-05

## Context
Collaborative filtering needs many users. Dogear starts with very few.

## Decision
Build a profile from works the user marked `READ` and rated 4–5 or left unrated. Query Elasticsearch `more_like_this` over genres, subjects, authors and descriptions. Works similar to `DID_NOT_FINISH` or 1–2-star books are down-ranked, and anything already shelved is excluded. New users pick favorite genres at signup, which seeds results with top-rated works in those genres.

## Alternatives
- **Collaborative filtering:** documented as a future extension once there is enough usage data.

## Consequences
Works for a single user from day one. Scoring rules are unit-testable.
