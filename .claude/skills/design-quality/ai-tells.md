# AI tells and what to do instead

Each tell is a **default** that shipped because nobody decided otherwise. Single tells are weak evidence and many appear in human work too (§7), so read this as a list of defaults to replace, each with the decision Dogear makes instead. Run it over every change before calling it done, and over every review.

The word lists are hard rules (r59, r60): a listed word in a string is a finding. The visual tells are judgement calls, except where a rule number makes them hard.

## Visual

| Default | Dogear's decision | Rule |
| --- | --- | --- |
| Indigo or purple accent; gradients on buttons, headlines or backgrounds | One accent from the paper-and-ink palette, flat fills | r14, r21 |
| One sans (Inter, system-ui) for everything | Serif titles, sans UI, each with a fixed job | r7 |
| Centered hero, generic headline, three equal cards with line icons | Real screenshots and covers lead; sections sized by content | r67 |
| Same radius and soft shadow on every surface | Radius and shadow per component role; dark mode uses lighter surfaces | r17, §7 |
| Even sections, identical spacing everywhere | Deliberate rhythm: big cover, tight metadata | r6 |
| Fade-in on scroll for every section | Motion only for feedback, orientation or continuity | r22 |
| Emoji as icons or bullets; glassmorphism; 3D blobs | One icon set drawn for the product; flat paper surfaces | r54, §7 |
| Generated illustrations or photos, no real product | Real app screenshots, real covers | r65, r67 |
| Dark hero sections, bento grids | Follow the system appearance; layout from content | §7 |
| Scaffold alt text, default social image, boilerplate meta description | Written per page | r68 |

## English copy

**Banned words** (r59, §7): unlock, seamless(ly), elevate, supercharge, dive in, delve, journey (and "your reading journey"), empower, effortless(ly), revolutionize, tapestry, testament, crucial, pivotal, robust, game-changer, curated (unless a person curated it). The research vocabulary list adds: underscore, showcasing, intricate, notably, fostering, ensuring, valuable insights.

**Banned patterns**, each with the replacement:

| Pattern | Write instead | Rule |
| --- | --- | --- |
| "serves as", "boasts", "features" | "is", "has" | §7 |
| "stands as", "plays a vital role", "setting the stage for" | The concrete fact | §7 |
| "not only … but also", "it's not X, it's Y" | One direct statement | §7 |
| Three-item lists and three-beat slogans by reflex | As many items as the facts | r61 |
| Em dashes as rhythm; bold for emphasis in running text | Commas, colons, periods; plain text | r55, §7 |
| -ing clauses claiming meaning ("highlighting its importance") | Cut the clause | §7 |
| Synonyms for one concept across screens | One term per concept | r49 |
| "Supercharge…", "Elevate your…", "Build faster. Ship smarter." | A claim only Dogear could make | r62 |
| "Let's get started!", "Here's what you need to know", "Oops!" | Say the next step plainly | r48, r52, r53 |
| Superlatives and hedges ("the best way to…", "might help you") | A concrete, checkable claim | r62, §7 |

## German copy

**Banned words and phrases** (r60): „Entdecke …“ as a headline opener, „Tauche ein“, „nahtlos“, „Erlebe …“, „Hebe … auf das nächste Level“, „eine Vielzahl von“, „perfekt geeignet“, „optimal abgestimmt“, „revolutionieren“, „optimiert“, „umfassend“, „zuverlässig“ as filler, „nicht nur …, sondern auch“, „mehr als nur …“, „mehr als ein X – es ist ein Y“, „nicht einfach X“.

**Banned patterns**, each with the replacement:

| Pattern | Write instead | Rule |
| --- | --- | --- |
| Em dashes (—) | En dash with spaces ( – ) or a comma | r55 |
| "…" or “…” | „…“ | r13 |
| Calqued English marketing verbs | What a German speaker would say about books | r60, §7 |
| „Features“, „Content“, „Experience“ | „Funktionen“, „Inhalte“, a plain verb | r58 |
| du and Sie mixed in one flow | du throughout | r56 |
| Explaining why something matters | State the fact | §7 |

## What replaces the defaults

- Concrete nouns from the product: books, covers, shelves, pages, reviews, genres.
- Short declarative sentences that end in a period.
- Real data in every screenshot and mockup: real titles, plausible page counts.
- A visible decision behind every value: a token name, a rule number, or a reason in the pull request.
