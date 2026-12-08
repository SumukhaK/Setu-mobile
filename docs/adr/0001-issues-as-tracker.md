# 0001 · GitHub Issues are the tracker

- **Status:** accepted
- **Date:** 2026-12-08
- **Supersedes:** the post-merge docs ritual used for AT-01 … AT-05.

## Context

The first five tickets used three hand-maintained documents together: `TDD_TICKETS.md`
as the plan and status table, `CODEBASE_MEMORY.md` as a repo scan plus active/completed
status, and `CURRENT_TASK.md` as the builder prompt. A post-merge ritual updated them.

That ritual drifted as soon as the merge path changed. After GitKeeper merged AT-06, the
ticket was still unchecked, the memory header still said “AT-06 prompt issued”, and the
builder prompt still pointed at AT-06. The docs also cannot act as a queue for an
automatic next-task pick.

## Decision

1. **One GitHub issue per ticket.** AT-01 … AT-06 are closed with a comment linking their
   PRs; AT-07 … AT-10 are open `task` issues.
2. **Status is derived.** Merging with `Closes #N` is the status update. `TDD_TICKETS.md`
   is an index, not a tracker.
3. **The builder prompt is generated** from the selected issue plus `prompts/task.md`;
   there is no hand-edited `CURRENT_TASK.md`.
4. **`CODEBASE_MEMORY.md` is retired.** Interfaces and module facts move to
   `TECHNICAL.md`; decisions move to `docs/adr/`; the file inventory becomes a generated
   code map.
5. **No docs-touch check and no ritual in the feature PR.** The worker still stops at the
   PR; the owner merges.
6. **No auto-merge.** GitKeeper may select the next issue and prepare a branch/PR under a
   bounded auto policy, but the owner still merges.

## Consequences

- Closing an issue is the only status edit; there is no merge-SHA or checkbox ritual.
- Auto-pick has a real queue: the oldest open `task` issue whose dependencies are closed.
- Architecture facts have a stable home and are reviewed when they change, not every merge.
- Follow-ups: adopt `tools/codemap.py`, split AD-1 … AD-14 into ADR files, and add the
  framework’s PR guard if Setu-mobile is to enforce the same deterministic checks.
