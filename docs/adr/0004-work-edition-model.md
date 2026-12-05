# 0004 – Books are works; editions hang off them

**Status:** Accepted · 2026-12-05

## Context
Open Library separates *works* (Dune) from *editions* (a specific printing with ISBN, page count and publisher).

## Decision
The API's **Book** is a work. Search, shelves, reviews and recommendations operate on works. **Editions** belong to a work and carry ISBN-10/13 (normalized to ISBN-13), page count, publisher and language. ISBN lookup returns the edition together with its work. A reading session may reference an edition (see 0008).

## Consequences
Reviews and ratings aggregate across editions, which matches how readers think about books.
