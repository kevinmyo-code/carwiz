# Recommendation: where decisions are recorded

Status: recommendation, not decided. Kevin settles it.

## Recommendation

Keep today's practice, and add one rule for decisions that carry reasons.

- Every decision gets one dated line under "Decided" in `docs/open-decisions.md`. That list is the index of all decisions.
- A decision that compared options or needs its reasons kept also gets a page under `docs/proposals/`. The page's `Status:` line says "decided" with the date. The dated line links to the page. The team workflow decision already works this way.
- A decision that changes an earlier one replaces the earlier line. The new line names the date of the decision it replaces. Git history keeps the old wording.
- The pull request that adds the line is where the decision is discussed. An issue may hold the debate, but the decision counts only once it is in the repository.

Add one check to `tools/checks/repo_check.py`. It fails when a line under "Decided" does not start with a date in the form `YYYY-MM-DD.`, or when a linked page does not exist.

## Why

- Agents keep no memory between sessions. `CLAUDE.md` already tells every session to read `docs/open-decisions.md` first. A decision listed there is found with no extra step.
- The QA reviewer reads the repository at the head commit. A decision in the repository is in front of it. A decision in an issue is not, unless the pull request links that issue.
- A pull request can change the code and the decision together. The decision then matches the code at every commit.
- The definition of done already says that a durable decision is written in `docs/`. This recommendation names the place.
- Numbered records add numbering, a template, and a status field to every decision. Most decisions so far fit in one line. The few that need reasons already get a proposal page.

## Options compared

| Need | Dated lines plus proposal pages (recommended) | Numbered records under `docs/adr/` | GitHub Issues or Discussions |
| --- | --- | --- | --- |
| An agent finds every decision | One list in a file that `CLAUDE.md` names. | A folder to list and read. | Needs `gh api` and a GitHub connection. Not in a checkout. |
| The QA reviewer sees it at the head commit | Yes. | Yes. | Only when the pull request links it. |
| Changes in the same pull request as the code | Yes. | Yes. | No. |
| Cost of a small decision | One line. | One file from a template. | One issue. |
| Reasons and options kept | On the proposal page. | In the record. | In the thread, mixed with the discussion. |
| A changed decision is easy to spot | The line is replaced and names the old date. | A new record marks the old one superseded. | The old thread stays open or closed with no link. |
| Kevin reads it on a phone | GitHub renders the file. | GitHub renders the file. | Best, in the GitHub app. |

## Risks

- The "Decided" list grows inside a file named for open decisions. When it passes about 30 lines, move it to `docs/decisions.md` and update the link in `CLAUDE.md`.
- `docs/proposals/` then holds both open and decided pages. The `Status:` line is the only marker. The `repo_check.py` rule can check that each linked page says "decided".
- A replaced line loses its old wording from the file. An agent that needs the history must run `git log -p` on the file.
- LEGION used numbered records. Code or notes copied from LEGION may cite an ADR number that has no match here. Quote the LEGION ruling into the carwiz line instead of citing the number.

## Sources

No outside sources. The facts come from `CLAUDE.md`, `docs/open-decisions.md`, `docs/proposals/team-workflow.md`, and `docs/cloud-agents.md`, read on 2026-12-11.
