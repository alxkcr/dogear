---
name: design-quality
description: "Dogear's design and copy standard: visual design, motion, accessibility, loading/empty/error states, English and German interface copy, store listings, landing page and email. Use for any UI work in `mobile/`, `web/` or email templates, for writing any user-facing text, and for reviewing changes that touch them."
---

# Design quality

Dogear should look and read like something a person designed on purpose. Most tells of generated UI are **defaults**: a value nobody chose (an indigo accent, one sans for everything, a centered hero over three cards, "Elevate your reading"). Every rule here replaces a default with a decision. When you notice you are reaching for a default, stop and make the decision.

Rule numbers such as (r14) point to section 9 of `docs/research/ui-quality.md`; (§3) points to a research section. The research holds the sources. ADR-0020 sets the accessibility baseline and the direction.

## Direction

- Warm and bookish: paper off-white background, ink text (r20).
- One accent color, for the primary action and selection only (r14).
- A serif for titles, a sans for the interface and body (r7).
- Book covers lead lists and detail screens, in a fixed 2:3 frame (r5).
- A dog-eared corner is the icon idea (ADR-0020).
- Every spacing, size, radius, color, type and duration value comes from `packages/design-tokens` (r1, r8, r23).
- German addresses the reader with "du" everywhere except the Impressum and privacy policy (r56, decided in issue #70).

## Building UI

1. Read the reference for each surface you touch:
   - [visual.md](visual.md): any screen, component or page. Layout, type, color, dark mode, motion.
   - [interaction.md](interaction.md): screens that load data, forms, navigation, permissions, and the accessibility baseline.
   - [copy.md](copy.md): any user-facing string. [copy-de.md](copy-de.md) as well for every German string.
   - [surfaces.md](surfaces.md): store listings, the landing page, email templates.
   - [ai-tells.md](ai-tells.md): every time, before you call the work done.
2. Design all four states of every screen and list up front: loading, empty, error, content (r32).
3. Write English and German strings in the same change, using the terms already in the locale files (r49).
4. Walk [checklist.md](checklist.md). The work is done when every applicable item passes and the pull request carries screenshots in light and dark mode, in English and German (r45).

## Reviewing UI changes

Reviews of a diff that touches `mobile/`, `web/` or email templates add a **Design** axis next to Standards and Spec; `docs/agents/code-review.md` describes how it runs.

1. Read the diff and the pull request's screenshots. Missing screenshots (light, dark, EN, DE) is a finding (r45).
2. Walk every item of [checklist.md](checklist.md) against the diff; read the reference file behind any item that applies.
3. Report each finding with file and line, the rule number, and the change that fixes it. Mark it **hard** (tokens, accessibility baseline, contrast, banned words, store limits) or **judgement** (visual tells and rhythm, which are heuristics per §7).
