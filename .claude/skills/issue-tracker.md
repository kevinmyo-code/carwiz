# Issue tracker: GitHub Issues

Tickets for this repository are GitHub Issues on `kevinmyo-code/carwiz`. Wayfinder maps and specs stay as markdown in `.scratch/`, tracked in git. Kevin decided this on 2026-12-11 as part of [the team workflow](../../docs/proposals/team-workflow.md).

The repository is public, so every issue is public. Put no keys, personal data, or device logs in an issue.

## Use the API

A cloud session reaches GitHub through `gh api` only. `gh issue` is refused.

	gh api repos/kevinmyo-code/carwiz/issues -f title="<title>" -f body="<body>"
	gh api "repos/kevinmyo-code/carwiz/issues?state=open&per_page=100"
	gh api repos/kevinmyo-code/carwiz/issues/<n>
	gh api repos/kevinmyo-code/carwiz/issues/<n>/comments -f body="<text>"
	gh api -X PATCH repos/kevinmyo-code/carwiz/issues/<n> -f state=closed

A pull request closes its ticket with `Closes #<n>` in the commit message or the pull request body.

## Write a ticket

- Give the goal in one or two sentences.
- List acceptance criteria under `## Acceptance criteria`, as behavior that a user or a test can observe. The QA session checks the pull request against this list.
- Add the `needs-kevin` label when the ticket waits on Kevin, and say what he must do.
- Add the `decision` label to research for an open decision.
- Kevin sets the order. Work the open ticket that he put first. When he has set no order, take the lowest number.

## Specs and maps

- Use one directory for each effort: `.scratch/<effort-slug>/`.
- The spec is `.scratch/<effort-slug>/spec.md`. The map is `.scratch/<effort-slug>/map.md`.
- Link the spec from each ticket that it covers.
- Commit a map or a spec when you change it. A file that is not committed does not exist for the next session.

## Wayfinding operations

`/wayfinder` uses these. The map is a file, and each child ticket is an issue.

- **Effort label.** Create a label `effort:<effort-slug>` once per effort, and put it on every child ticket.
- **Child ticket.** An issue whose body starts with a `Type:` line: `research`, `prototype`, `grilling`, or `task`. The question follows.
- **Blocking.** A `Blocked by: #N, #N` line near the top of the body. A ticket is unblocked when every issue it lists is closed.
- **Frontier.** Open issues with the effort label and without the `claimed` label, whose blockers are all closed. The lowest number goes first.
- **Claim.** Add the `claimed` label before you do any work.
- **Resolve.** Post the answer as a comment that starts with `## Answer`, then close the issue. Add a one-line summary and a link to the map's Decisions so far section.

Issues get their numbers when you create them. Create the tickets first, then edit each body to add its `Blocked by` line.

## Refer to a ticket by its name

In anything Kevin reads, call a ticket by its title and link the issue.
