# Issue tracker: local markdown

This file is the default until the owner picks a tracker. The tracker is an open decision. See [the open decisions](../../docs/open-decisions.md).

Issues and specs for this repository live as markdown files in `.scratch/`. Git tracks the maps, the tickets, and the research findings, so a cloud session can read them. Git ignores every other file under `.scratch/`. The rules are in `.gitignore`.

Commit a map or a ticket when you change it. A file that is not committed does not exist for the next session.

## Conventions

- Use one directory for each effort: `.scratch/<effort-slug>/`.
- The spec is `.scratch/<effort-slug>/spec.md`.
- Each ticket is one file at `.scratch/<effort-slug>/issues/<NN>-<slug>.md`, numbered from `01`. Never put all tickets in one file.
- A `Status:` line near the top of each ticket records its state.
- Comments go at the bottom of the file under a `## Comments` heading.

This repository has no triage labels. When a skill tells you to apply a triage label, skip that step.

## When a skill says "publish to the issue tracker"

Create a new file under `.scratch/<effort-slug>/`. Create the directory if it does not exist.

## When a skill says "fetch the relevant ticket"

Read the file at the path. The user normally gives the path or the ticket number.

## Wayfinding operations

`/wayfinder` uses these. The map is one file, and each ticket is one child file.

- **Map.** `.scratch/<effort>/map.md` holds the Destination, Notes, Decisions so far, and Fog sections.
- **Child ticket.** `.scratch/<effort>/issues/NN-<slug>.md`, numbered from `01`, with the question in the body. A `Type:` line records the ticket type: `research`, `prototype`, `grilling`, or `task`. A `Status:` line records `claimed` or `resolved`.
- **Blocking.** A `Blocked by: NN, NN` line near the top. A ticket is unblocked when every ticket it lists is `resolved`.
- **Frontier.** Scan `.scratch/<effort>/issues/` for tickets that are open, unblocked, and unclaimed. The lowest number goes first.
- **Claim.** Set `Status: claimed` and save before you do any work.
- **Resolve.** Append the answer under an `## Answer` heading and set `Status: resolved`. Then add a one-line summary and a link to the map's Decisions so far section.

Ticket file names are numbered in advance, so you can write the `Blocked by` lines when you create the tickets. Wayfinder's two-pass "create, then wire" step is for trackers that assign ids on creation. Skip the second pass here.

### Refer to a ticket by its name

In anything the owner reads, call a ticket by its title, not by `01` or `02`. Make the title a link to the file.
