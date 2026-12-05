# 0005 – Curated genre taxonomy mapped from subjects

**Status:** Accepted · 2026-12-05

## Context
Open Library has free-text *subjects* ("Fiction, science fiction, general", "Space warfare"), no genres.

## Decision
A fixed enum of ~25 genres. During import, rule-based keyword matching maps subjects to genres, and a work can have several. Raw subjects remain stored as searchable tags.

## Consequences
Genre filtering is reliable and the API contract is stable. The mapping rules are pure functions with dense unit tests. Misclassifications are fixed by editing rules and re-running the import.
