---
name: sitrep
description: Situation report. Use when the user types /sitrep, "sitrep", "what's in flight", "whats in progress", "tldr everything", "what's going on", or asks for everything in progress / planned / done / what needs them. Four short tables: IN FLIGHT, PLANNED, DONE (today), NEEDS YOU. Caveman words, no essay.
---

# sitrep

Four tables, nothing else except one header line and one "needs you" line. Style: `.claude/rules/reply-style.md` (short words, no em dashes, no emojis). Read only: never change threads, PRs, CI or deploys.

## Gather (fast, parallel where possible)

1. **This conversation first.** Your own context is the best source: agents spawned, review verdicts, merges, and the user's open questions.
2. **Project threads** (when the project tools exist): list threads active today and their state (working, blocked, review_ready, done, failed). Blocked = waiting on the user.
3. **PRs:** the project's PR list tool if present, else `gh pr list --repo <owner/repo> --state all --limit 30 --json number,title,state,isDraft,mergedAt,reviewDecision,statusCheckRollup`. Open + failing checks = IN FLIGHT or NEEDS YOU; merged today = DONE.
4. **CI on the default branch:** `gh run list --branch dev --limit 5`.
5. **Project memory:** today's entries for rulings and plans.

Skip anything slow (cap each command at 60 s). If a source fails, say "threads unreadable" etc. in the header line; don't guess.

## Output

Line 1: `Sitrep HH:MM (user's time zone). dev <sha8>. CI <green/red>.`

**IN FLIGHT** (being built, reviewed, shipped right now)
| # | Item | What it is | State | Next |
- What it is = a plain description in 4-10 words, what it does for the user. Same column in all three tables.
- State in 2-5 words: "building", "CI running", "review round 2", "waiting on CI".
- Next = the very next step, 2-6 words.

**PLANNED** (queued, approved but not started, waiting on the user, or blocked)
| # | Item | What it is | Waiting on |
- Waiting on: "you: <exact words or tap>", "after <item>", "nothing, queued".
- A blocker that is a step ("review", "merge") must say whether anyone is doing it. "nothing, queued" or "nobody on it" for a user-requested item is a flag: say so in the Needs you line.

**DONE** (today, newest first)
| Time | Item | What it is | Result |
- Result: "merged", "live", "approved", "stopped: <why>".

**NEEDS YOU** (everything the user owes, most blocking first)
| # | Item | What it is | What to give | Unblocks |
- What to give = the exact words, tap or action, e.g. `say "your picks"`, `merge PR 12`.
- Unblocks = the PLANNED or IN FLIGHT item it frees, 2-6 words.
- Include questions waiting on their answer (list the choices and Claude's pick inline when short).
- Empty table: one row `| - | nothing | | | |`.

Last line: `Needs you:` the count of NEEDS YOU rows, or `nothing`.

## Rules
- Each table row under ~20 words. Item names the user would recognise (feature names, not branch names).
- Merge duplicates. Drop trivial housekeeping.
- No personal data or secrets.
