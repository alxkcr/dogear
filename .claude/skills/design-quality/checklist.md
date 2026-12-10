# Review checklist

One line per rule; the reference file named in each heading holds the detail. (rN) is rule N in `docs/research/ui-quality.md` section 9. Mark each item pass, fail or not applicable. **H** marks a hard rule; the rest are judgement calls.

## Evidence

- [ ] **H** Screenshots in light and dark mode, in English and German (r45)
- [ ] **H** One key screen checked with a screen reader, largest text size, reduced motion and grayscale (r46)
- [ ] **H** Android: Accessibility Scanner and Play pre-launch report clean for targets, contrast and labels (r47)

## Visual ([visual.md](visual.md))

- [ ] **H** Every spacing, radius, size, color, type and duration value comes from tokens; spacing on the 4/8 grid (r1, r8, r23)
- [ ] One primary focus per screen, secondary items quieter (r2)
- [ ] **H** Content inside the safe area (r3)
- [ ] About 12 pt around bezeled controls, 24 pt around others (r4)
- [ ] Covers in the 2:3 frame with a placeholder; covers lead the layout (r5)
- [ ] Deliberate rhythm, not uniform sections (r6)
- [ ] **H** Two families: serif titles, sans UI (r7)
- [ ] **H** Body at least 16 sp / 17 pt, nothing under 11 pt; line height 120–145% (r8, r9)
- [ ] Thin weights only at display sizes (r12)
- [ ] **H** Text scales to 200% without clipping; no font-scale cap below 2 (r10, r11)
- [ ] One accent, used for the primary action and selection only (r14)
- [ ] **H** Contrast 4.5:1 text, 3:1 large text and controls, in light and dark (r15)
- [ ] **H** Separate dark values per token; elevation by lighter surface; covers dimmed (r16, r17, r18)
- [ ] Paper off-white and ink, flat fills (r20, r21)

## Motion ([visual.md](visual.md))

- [ ] Each animation has a purpose; frequent interactions use platform motion (r22, r28)
- [ ] Durations 100–400 ms, exits shorter; decelerate in, accelerate out; no overshoot on opacity or color (r23, r24, r25)
- [ ] **H** Reduced motion turns movement into fades, read at runtime; shimmer stops (r26, r29)
- [ ] **H** Input works during animation (r27)

## Interaction and accessibility ([interaction.md](interaction.md))

- [ ] **H** Targets 44 pt / 48 dp / 24 CSS px (44 for primary web controls) (r30)
- [ ] Five labeled tabs, visible for guests (r31)
- [ ] **H** Loading, empty, error and content states all designed (r32)
- [ ] Loading indicator matches the wait; "no results" only after loading (r33, r35)
- [ ] Empty states name what belongs there and offer the action (r34)
- [ ] **H** Field errors next to the field, after blur, with a fix; input kept; paste allowed (r36, r37)
- [ ] **H** Status changes announced without moving focus (r38)
- [ ] Haptics by meaning, next to visible feedback (r39)
- [ ] Permission asked at the moment of use, with a purpose string and a settings link after denial (r40)
- [ ] No carousel onboarding; text-free launch screen (r41, r42)
- [ ] Destructive actions confirm once and name the loss; reversible ones offer undo (r43)
- [ ] **H** Every control has a purpose label; list labels unique; decoration hidden (r44)
- [ ] **H** No meaning by color alone (r19)

## Copy ([copy.md](copy.md), [copy-de.md](copy-de.md))

- [ ] Buttons are verbs naming the result (r48)
- [ ] One term per concept, matching the locale files and `GLOSSARY.md` (r49)
- [ ] Sentence case; no "we"; few possessives (r50, r51)
- [ ] Errors say what happened and the fix, no blame (r52)
- [ ] **H** No exclamation marks, no emoji (r53, r54)
- [ ] **H** Curly quotes in English, „…“ in German (r13)
- [ ] **H** German: du throughout, no em dashes, Durchkopplung (r55, r56, r58)
- [ ] German strings fit the narrowest layout at real length (r57)
- [ ] Claims only Dogear could make; no reflexive triplets (r61, r62)

## AI tells ([ai-tells.md](ai-tells.md))

- [ ] **H** No word from the English or German banned lists (r59, r60)
- [ ] No visual default from the table left in place (r21, r67, §7)

## Store, landing, email ([surfaces.md](surfaces.md))

- [ ] **H** Field limits; no emoji, caps, rankings or prices in names (r63)
- [ ] First description sentence says what Dogear does (r64)
- [ ] Screenshots from the real app, in use, dark shot included, localized (r65, r66)
- [ ] Landing page led by real screenshots and covers (r67)
- [ ] Alt text and meta descriptions written per page (r68)
