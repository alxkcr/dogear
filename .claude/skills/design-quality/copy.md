# Interface copy

Rules for every user-facing string in both languages, with English examples. German-specific rules are in [copy-de.md](copy-de.md); banned words and phrases for both languages are in [ai-tells.md](ai-tells.md). (rN) is rule N in `docs/research/ui-quality.md` section 9.

## Voice

Plain, warm and specific, like a well-run bookshop: it talks about books, shelves, pages and reviews, and says exactly what happens. It states facts in short sentences and never sells to someone who already has the app (§6, r62).

## Rules

- **Buttons and links are verbs naming the result**: "Save review", "Start reading", "Add to shelf". Not "OK", "Submit", "Let's go" or "Click here" (r48).
- **One term per concept.** A shelf is always a shelf, a review always a review. Reuse the key that already exists in the locale files before adding a new one, and use `GLOSSARY.md` terms for domain concepts (r49).
- **Sentence case** for all English UI text: titles, buttons, tabs, menu items (r50).
- **Talk about the reader's things directly**: "Shelves", "Reading", "Reviews". No "we", few possessives (r51).
- **Errors say what happened and how to fix it**, without blame: "Choose a password with at least 8 characters", "Can't reach Dogear. Check your connection and try again." Plain words in place of "invalid", "illegal", "incorrect", "oops" or jokes (r52).
- **Periods, not exclamation marks.** UI copy ends calmly (r53).
- **Words, not emoji**, in copy, buttons, headings, store titles and feature lists (r54).
- **Commas, colons and periods carry the sentence.** At most one em dash per screen in English; none in German (r55).
- **Lists have as many items as the facts**: two, four or five are fine. Headlines make one claim, not a three-beat slogan (r61).
- **Claims only Dogear could make.** Every headline and description names something concrete: books, shelves, pages read, reviews. If it would fit a banking app, rewrite it (r62).
- **Curly quotes** in typeset text: “…” and ’ in English (r13).
- **Link to settings** instead of describing the path to them (§6).
- **Name the user's language**, not the API's: "Couldn't load your shelves", never an HTTP status or exception name (§6).

## Examples

| Situation | Write |
| --- | --- |
| Empty reading section on Home | "Nothing on the go. Books you start show up here with the page you reached." |
| Search with no match | "No books match “dun”. Check the spelling or try the author's name." |
| Review saved | "Review saved." |
| Delete account confirm | "Delete your account? Your shelves, reading history and reviews are removed for good." + "Delete account" |
| Camera purpose string | "Dogear uses the camera to scan a book's barcode and find that edition." |
| Unverified email banner | "Confirm your email to recover your account later." + "Resend email" |

The examples show the rules; they are not approved strings. Write each string for its screen.
