@AGENTS.md
@.agents/rules/android-java.md
@.agents/rules/git-workflow.md
@.agents/rules/grounding.md
@.agents/rules/locked-decisions.md

## Claude Code specifics
- Project skills live in `.claude/skills/` (`/start-feature`, `/finish-feature`); they follow the same
  steps as the Antigravity workflows in `.agents/workflows/`.
- Before editing, read the relevant section of `docs/product-spec.md` instead of guessing scope.
- Personal, non-shared notes go in `CLAUDE.local.md` (git-ignored).
