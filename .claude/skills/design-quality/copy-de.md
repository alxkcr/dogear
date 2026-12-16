# German copy

Everything in [copy.md](copy.md) applies to German too. These rules add what German needs. (rN) is rule N in `docs/research/ui-quality.md` section 9.

## Rules

- **Du everywhere**: app, website, store listings, emails, legal-adjacent screens such as account deletion. Only the Impressum and the privacy policy are formal. Never mix du and Sie in one flow (r56, issue #70).
- **Write German, not translated English.** Start from what a German speaker would say on that screen, then check it says the same thing as the English string. Word order, sentence length and verb choice may differ (§7).
- **Buttons are infinitive verbs naming the result**: „Rezension speichern“, „Lesen beginnen“, „Ins Regal stellen“ (r48).
- **Quotation marks** are „…“ (low opening, high closing) (r13).
- **Dashes.** The Gedankenstrich is an en dash with spaces ( – ). Em dashes are wrong in German (r55).
- **Plain German words** in place of anglicisms that have one: „Funktionen“ not „Features“, „Inhalte“ not „Content“. English compounds follow Durchkopplung: „E-Mail-Adresse“, „Google-Konto“ (r58).
- **Natural address**: direct „du“ and everyday conjunctions; never the third-person „Benutzer“ (§6).
- **Length.** German strings run up to 2–3× the English length for short labels. Check each one at real length in the narrowest layout (tabs, buttons, chips) and at 200% text size; shorten the German wording or let the layout wrap, never truncate a label (r57).
- **Sentence case** applies as German grammar allows: nouns keep their capital, everything else follows the sentence (r50).

## Examples

| Situation | Write |
| --- | --- |
| Empty reading section on Home | „Gerade liest du nichts. Bücher, die du anfängst, stehen hier mit der Seite, bis zu der du gekommen bist.“ |
| Search with no match | „Keine Bücher zu ‚dun‘ gefunden. Prüf die Schreibweise oder such nach dem Autor.“ |
| Review saved | „Rezension gespeichert.“ |
| Delete account confirm | „Konto löschen? Deine Regale, dein Leseverlauf und deine Rezensionen werden endgültig entfernt.“ + „Konto löschen“ |
| Camera purpose string | „Dogear nutzt die Kamera, um den Barcode eines Buchs zu scannen und genau diese Ausgabe zu finden.“ |

The examples show the rules; they are not approved strings.
