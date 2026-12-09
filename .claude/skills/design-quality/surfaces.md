# Store listings, landing page and email

Copy on these surfaces follows [copy.md](copy.md), [copy-de.md](copy-de.md) and [ai-tells.md](ai-tells.md); this file adds what each surface needs. (rN) is rule N in `docs/research/ui-quality.md` section 9.

## App Store and Google Play

| Field | Limit |
| --- | --- |
| App Store name, Play title | 30 characters (r63) |
| App Store subtitle | 30 characters (r63) |
| App Store promotional text | 170 characters (§8) |
| App Store keywords | 100 characters, comma-separated, no spaces, no "app", no plurals of included words, no competitor names (§8) |
| Play short description | 80 characters (r63) |

- Name, title and subtitle carry words only: no emoji, ALL CAPS, rankings, prices, "free" or "new" (r63).
- The first description sentence says what Dogear does in plain words, for example "Track the books you read, keep shelves and write reviews." (r64)
- Screenshots come from the real app with realistic data and show it in use. Login and splash screens stay out. Put the key UI in the first three, include one dark-mode shot, keep captions under 20% of the image (r65). Play screenshots are at least 1080 px, without fingers or device frames, and alt text never starts with "image of" (§8, r68).
- The Play feature graphic is 1024×500 with key elements centered, no device frames or badges, on a background other than plain white, black or dark gray (§8).
- Screenshots, previews and listing text exist in English and German (r66).

## Landing page (`web/`)

- Real app screenshots and real covers carry the page. The layout follows the content: a strong first screen that shows the app, then sections whose size matches what they say (r67, r6).
- The headline is a claim only Dogear could make (r62).
- Store badges link to both stores; German lives under `/de/` with its own copy, not a word-for-word translation (r66, ADR-0017).
- Each page has its own alt text, meta description and social preview image (r68).
- The web visual rules are the app's: same tokens, same type pairing, same accent, light and dark via `prefers-color-scheme` (r1, r7, r14, r16).

## Email templates (later)

The research has no email-specific sources yet; these rules apply the general ones. Extend `docs/research/ui-quality.md` with email client guidance before building the first template.

- Copy follows the interface rules: du in German, verbs on buttons („E-Mail bestätigen“, "Confirm email"), no exclamation marks or emoji, one term per concept (r48, r53, r54, r56).
- One accent color for the single call to action; text pairs meet 4.5:1 in light and dark clients (r14, r15).
- Every image has written alt text; the message reads completely with images blocked (r68).
- The subject line says what the email is about: "Confirm your email for Dogear", not a slogan (r62).
