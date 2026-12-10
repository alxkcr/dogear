# Dogear

Open-source book tracking, discovery and review API. Java 25, Spring Boot 4.2, modular monolith. Architecture decisions live in `docs/adr/`.

The API lives in `server/`: run Maven and Compose from there (`cd server && ./mvnw verify`, `cd server && docker compose up`). See `server/README.md`.

## Agent skills

### Issue tracker

Issues and specs live in GitHub Issues on `alxkcr/dogear`, managed with `gh`. See `docs/agents/issue-tracker.md`.

### Triage labels

Default vocabulary: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: `GLOSSARY.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.

### UI work

Every UI task in `mobile/`, `web/` or email templates loads the `design-quality` skill first. UI pull requests include screenshots in light and dark mode, in English and German.

### Code review

Reviews of changes touching `mobile/`, `web/` or email templates add a third axis, Design, checked against `.claude/skills/design-quality`, next to Standards and Spec. See `docs/agents/code-review.md`.
