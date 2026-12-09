# Dogear

Dogear is a book tracking, discovery and review API. Its catalog comes from Open Library; everything users add (shelves, sessions, reviews) is Dogear's own.

## Language

### Catalog

**Book**:
An Open Library work, identified by its **Open Library key**. The unit that users shelve, review and get recommended (ADR 0004).
_Avoid_: Work, title, volume

**Edition**:
One published form of a **Book**, with its own ISBN-13, publisher, language, publication date and page count.
_Avoid_: Printing, version, release

**Author**:
A person credited on a **Book**, identified by an Open Library author key.
_Avoid_: Writer, creator

**Open Library key**:
The identifier Open Library gives a **Book** (`/works/OL…W`), **Edition** (`/books/OL…M`) or **Author** (`/authors/OL…A`). Dogear's own IDs are UUIDs; the key links back to Open Library.
_Avoid_: OLID, external ID

**Genre**:
One of 26 fixed, curated categories (such as `FANTASY` or `SCIENCE_FICTION`) assigned to a **Book** by mapping its **Subjects** (ADR 0005).
_Avoid_: Category, tag

**Subject**:
A raw Open Library subject string on a **Book**, kept as a searchable tag and used to derive **Genres**.
_Avoid_: Keyword, topic

**Seed import**:
The admin-started batch job that loads the 20,000 most popular **Books** from the Open Library dumps (ADR 0003). **Books** it loads have the source `SEED`.
_Avoid_: Catalog sync, crawl

**On-demand import**:
Pulling a single **Book** from the Open Library API when a user looks up something the catalog doesn't have yet. **Books** it loads have the source `ON_DEMAND`.
_Avoid_: Lazy import, fallback import

**Cover**:
The medium and large image of a **Book**, copied from the Open Library Covers API into Dogear's own bucket (ADR 0006). A Cover is `STORED`, `MISSING` or `REMOVED`.
_Avoid_: Thumbnail, jacket

### Accounts

**User**:
A person with a Dogear account: email, display name, **Role**, **Favorite genres** and **Profile visibility**.
_Avoid_: Member, customer, account (for the person)

**Verified email**:
A **User**'s email address confirmed through a single-use link. Writing or reporting a **Review** and making a **Public profile** need one.
_Avoid_: Confirmed account, activated user

**Refresh token**:
A long-lived, single-use token a **User** trades for a new access token and a new refresh token. Stored hashed, rotated on every use.
_Avoid_: Session token, remember-me token

**Role**:
`USER` or `ADMIN`. An admin runs imports and **Moderation**.
_Avoid_: Permission, group

**Linked identity**:
A Google or Apple sign-in attached to a **User**, identified by the provider and its subject ID.
_Avoid_: Social account, OAuth account

**Favorite genres**:
The **Genres** a **User** picks, used for the **Cold start** of **Recommendations**.
_Avoid_: Interests, preferences

**Profile visibility**:
`PRIVATE` or `PUBLIC`. Only a public **User** has a **Public profile**.
_Avoid_: Privacy setting

**Public profile**:
A **User**'s shelves, **Reviews** and yearly stats, readable by anyone, when their **Profile visibility** is `PUBLIC`.
_Avoid_: Profile page, user page

### Tracking

**Shelf**:
All **Shelf entries** of one **User**.
_Avoid_: Library, list, collection

**Shelf entry**:
One **Book** on a **User**'s **Shelf**, with a **Shelf status**. At most one per **User** and **Book**.
_Avoid_: Shelf item, saved book

**Shelf status**:
Where a **Book** stands for a **User**: `WANT_TO_READ`, `READING`, `READ` or `DID_NOT_FINISH`. `READING` goes with an open **Reading session**.
_Avoid_: State, list name

**Reading session**:
One read-through of a **Book**, belonging to a **Shelf entry**: optional **Edition**, total pages, start and end dates, and a **Session outcome**. A re-read is a new session; at most one is open per **Shelf entry** (ADR 0008).
_Avoid_: Read, attempt, read-through

**Session outcome**:
`IN_PROGRESS`, `FINISHED` or `ABANDONED`.
_Avoid_: Result, session status

**Progress entry**:
An append-only record of the page a **User** reached in a **Reading session**, and when. Percentages are derived, never stored.
_Avoid_: Progress update, checkpoint, bookmark

**Currently reading**:
The open **Reading sessions** of a **User**, ordered by latest activity: the first thing the mobile app shows.
_Avoid_: Now reading, in progress list

### Reviews

**Review**:
A **User**'s **Rating** of a **Book**, with optional text and a **Spoiler** flag. At most one per **User** and **Book**, and only for a **Book** the **User** has started (ADR 0014).
_Avoid_: Comment, post

**Rating**:
Whole stars from 1 to 5, part of a **Review**.
_Avoid_: Score, stars

**Spoiler**:
A flag on a **Review** whose text gives away the plot.
_Avoid_: Content warning

**Average rating**:
The mean **Rating** of a **Book**'s visible **Reviews**, stored on the **Book** with the review count.
_Avoid_: Score, popularity

**Review report**:
A **User**'s complaint about someone else's **Review**, with a reason. At most one per **User** and **Review**.
_Avoid_: Flag, complaint

**Hidden review**:
A **Review** taken out of the **Book**'s list and the **Average rating** after its third distinct **Review report**, until an admin restores or deletes it.
_Avoid_: Auto-hidden, removed, suppressed

**Moderation**:
An admin's decision on a reported or **Hidden review**: restore it and dismiss its **Review reports**, or delete it with them.
_Avoid_: Review queue, takedown

### Discovery

**Taste profile**:
The **Books** a **User** liked (`READ`, unrated or rated 4–5) and disliked (`DID_NOT_FINISH`, or rated 1–2), as input to **Recommendations** (ADR 0009).
_Avoid_: Preferences, history

**Recommendation**:
A **Book** similar to the liked **Books** of a **Taste profile** and unlike its disliked ones, never one already on the **User**'s **Shelf**.
_Avoid_: Suggestion, pick

**Cold start**:
Recommending without liked **Books**: the top-rated **Books** in the **User**'s **Favorite genres**.
_Avoid_: Fallback, default recommendations

**Search result source**:
`dogear` for a **Book** in the catalog, `openlibrary` for an Open Library hit not imported yet. Opening an `openlibrary` result runs an **On-demand import**.
_Avoid_: Origin, provider
