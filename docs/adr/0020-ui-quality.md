# 0020 – UI quality and accessibility baseline

**Status:** Accepted · 2026-12-09

## Decision
- **Research first:** `docs/research/ui-quality.md` collects guidance from primary sources: Apple Human Interface Guidelines, Material 3, WCAG 2.2, Nielsen Norman Group, platform motion guidance, color theory and published lists of tells that mark design and copy as AI-generated.
- **A `design-quality` skill** in `.claude/skills/`, written from that research and referenced from CLAUDE.md. It applies to every UI task: app, website, store listings and later email templates. It covers visual design, interface copy in English and German, and a review checklist. `/code-review` checks UI changes against it as a third axis next to Standards and Spec.
- **Visual direction:** warm and bookish. Paper off-white and ink, one accent color, a serif for titles and a sans for the interface, covers leading the layout, a dog-eared corner as the icon idea. Spacing, type and color come only from `packages/design-tokens`.
- **Design before code:** a design system and mockups of the key screens are reviewed on a canvas before screens are built.
- **Accessibility baseline:**
  - WCAG 2.2 AA contrast in light and dark mode
  - text scaling up to 200% without clipping
  - a screen-reader label on every control
  - touch targets of at least 44 pt / 48 dp
  - reduced motion respected: movement becomes a fade
  - no meaning carried by color alone
- **Evidence in every UI pull request:** screenshots in light and dark mode and in both languages.

## Alternatives
- **An off-the-shelf component kit with its default look:** fast, but looks like every other app. Rejected.
- **Quality by taste in review only:** not repeatable across agents. Rejected.
