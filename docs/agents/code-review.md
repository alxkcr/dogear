# Code review

How reviews in this repo extend the two-axis `/code-review` (Standards and Spec).

## Design axis

When the diff touches `mobile/`, `web/` or email templates, the review runs a third axis, **Design**, next to Standards and Spec (ADR-0020).

- Run it as a third parallel sub-agent with a fresh context, issued together with the Standards and Spec sub-agents.
- Its prompt carries both diff commands, the commit list, the pull request's screenshots if there is a pull request, and this brief: "Load the `design-quality` skill from `.claude/skills/design-quality/` and follow its *Reviewing UI changes* section. Report each finding with file and line, the rule number, the fix, and whether it is hard or a judgement call. Under 400 words."
- Report it under a `## Design` heading after `## Standards` and `## Spec`, unmerged with the other two, and add its finding count and worst issue to the closing summary line.

A diff that touches none of those paths has no Design axis; say so in one line.
