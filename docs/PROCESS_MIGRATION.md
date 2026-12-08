# Setu-mobile process: from a docs ritual to Issues and derived status

This records why the Setu-mobile workflow changed after the first GitKeeper run, what
was kept, and what is deliberately not automated.

## The earlier process

AT-01 … AT-05 were run as a docs-first pipeline:

- `docs/TDD_TICKETS.md` was the ordered plan and the status table.
- `docs/CODEBASE_MEMORY.md` was a repo-scan replacement: interfaces, SDK bindings,
  architecture decisions, the active ticket, completed tickets and open items.
- `docs/prompts/CURRENT_TASK.md` held the full builder prompt for the active ticket.
- After a merge, a **post-merge ritual** updated the ticket checkbox, the memory header
  and the completed-ticket table, and wrote the next builder prompt.

That worked for a single architect and a single builder: the contract was explicit,
the ticket text carried the SDK details, and the builder prompt was self-contained.

## What changed when GitKeeper ran AT-06

GitKeeper reviewed PR #18, ran the fix rounds and merged it. It did **not** update the
docs, because that was never part of its contract:

- `TDD_TICKETS.md` still showed AT-06 unchecked.
- `CODEBASE_MEMORY.md` still said “main @ 0df9eaa (AT-05 merged, AT-06 prompt issued)”
  and listed AT-06 as the active ticket.
- `CURRENT_TASK.md` was still the AT-06 builder prompt.

So the ritual was not wrong because GitKeeper forgot it. The ritual was a **second,
manual status system** living beside the code and the PRs. It drifted as soon as the
merge stopped going through the ritual.

The same run also exposed why the ritual blocks automation: GitKeeper can only pick the
next task if the next task is a machine-readable work item. A checkbox table and a free-form
prompt are not a queue.

## Principles we are enforcing

From Vibe-code-Architect:

1. **Deterministic first, prose last.** A rule a script can check is a script.
2. **Status is derived.** GitHub Issues are the tracker; the code map is generated.
3. **One issue → one branch → one PR → stop.** The worker does not plan the next task.
4. **Humans judge and merge.** GitKeeper never merges or calls a model by itself.
5. **Bounded autonomy.** Worker execution is opt-in and capped.

## The migration

1. **Every ticket is an issue.**
   - AT-01 … AT-06 are closed issues with a comment linking their PRs:
     #4, #6, #8, #12, #15, #18.
   - AT-07 … AT-10 are open `task` issues. AT-07 is the next one.
2. **`TDD_TICKETS.md` is an index.** It links tickets to issues and keeps the audit
   context. It no longer has checkboxes or status.
3. **`CURRENT_TASK.md` is generated.** The prompt comes from the selected issue plus
   `prompts/task.md`; it is not hand-edited after a merge.
4. **Memory is split.**
   - Interfaces, module map, SDK bindings and test seams go to `TECHNICAL.md`.
   - Decisions go to `adr/` (incrementally; AD-1 … AD-14 are still in `TECHNICAL.md`).
   - The file/symbol inventory becomes a generated code map.
   - Status, active/completed tickets and open items are removed; they are issues.
5. **The post-merge ritual is deleted.** Merging with `Closes #N` is the status update.

## What we deliberately did not do

- **Do not put the ritual in the feature PR.** It violates one-issue/PR, surgical
  changes and “the worker stops at the PR”, and it makes the worker write the next task.
- **Do not add a required docs-touch check.** It checks that files changed, not that
  they are true, and it teaches agents to edit docs to pass CI.
- **Do not auto-merge.** The owner still merges. Auto-pick may prepare the next issue
  and PR, but merge stays human.
- **Do not auto-pick before the queue exists.** GitKeeper cannot select a task from a
  checkbox table reliably.

## What GitKeeper does next

With issues in place, GitKeeper can:

1. select the oldest open `task` issue whose dependencies are closed,
2. generate the worker prompt from the issue,
3. prepare the branch/PR,
4. run the existing review → fix → merge loop.

Limits remain explicit: one in-flight task per repo, a daily cap, no auto-merge, and a
stop on blocked/worker-no-progress/CI-infrastructure failure. Until that policy is
written down, GitKeeper only **shows** the next issue and waits.

## Which layer catches agent mistakes (live log)

Small sample from the AT-06 live run and the AT-07 build. The question is which
deterministic layer deserves the next investment.

| Where | Finding | Layer that should catch it | Actual catcher |
| --- | --- | --- | --- |
| AT-06 r1 | `PairFailed` repeated/stale behaviour | test | reviewer; the test only covered one failure |
| AT-06 r1 | coroutine opt-in warning | compiler/lint | compiler warning; CI did not fail |
| AT-06 r1 | red-run proof was partial | test/proof | reviewer |
| AT-06 r2 | dead `PairFailure.id` | static/dead-code | reviewer |
| AT-06 r2 | equality-based clearing resurfaced after reconnect | test | reviewer; no reconnect-cycle test |
| AT-06 r2 | `@OptIn` on the property did not cover the initializer | compiler/lint | compiler warning |
| AT-06 r3 | weak `.value` assertion instead of an emission | test review | reviewer |
| AT-06 r3 | duplicated message `when` | review/maintainability | reviewer |
| AT-07 | `LongParameterList` in the test helper | detekt/lint | detekt (failed the gate) |
| AT-07 | SDK field/type mismatch risk (`DeviceSession`, `PathState`) | compiler | compile + SDK inspection |

**Tally so far:** hard type errors **0**; compiler/lint warnings **3**; test or proof
gaps **4**; review/design/dead-code **4**.

The useful conclusion is preliminary, not universal: strong types and the SDK AAR catch
shape errors cheaply; the expensive misses are **behavioural tests/proof** and warnings
that CI does not fail on. That points at `allWarningsAsErrors` for main source sets and a
stronger weak-test review, not at more prose rules.

On PR size: the review fixes were small; the problem was correctness and proof, not
bloat. One PR is not enough to answer “smaller vs cleaner”; keep measuring changed
files/lines per ticket.

Update this section after each ticket; the numbers are only useful over a larger sample.

## Follow-ups

- Adopt `tools/codemap.py` and a CI freshness check.
- Split the remaining AD-1 … AD-14 into `docs/adr/`.
- Add the framework's PR guard (issue link, size, tests, verification) if Setu-mobile
  is to enforce the same deterministic checks as GitKeeper.
