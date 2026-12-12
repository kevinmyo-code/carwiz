# Proposal: team workflow

Status: decided on 2026-12-11. Kevin approved it on 2026-12-11, then changed the method to checkpoint sprints the same day. The decision is recorded in [the open decisions](../open-decisions.md). The steps under "What changes after approval" that are not done yet are listed there.

This page answers the first row of the open decisions. It recommends the method, the branching model, the review rules, the definition of done, and the tracker. Kevin gave four constraints, and the proposal keeps all of them:

- pstack already covers the lead developer and the junior developers, so the team adds no other orchestrator.
- Kevin is the product manager. He settles open decisions and owns priorities.
- One independent QA review runs before anything merges.
- The QA reviewer is a separate session that sees only the pull request and CI. It does not see the developer's reasoning.

## Roles

| Role | Who | Owns |
| --- | --- | --- |
| Product manager | Kevin | Priorities, open decisions, the merge into `master`. |
| Lead developer | A cloud session that runs `poteto-mode` | One ticket from start to pull request. It plans, delegates, and reviews its subagents' work. |
| Junior developers | `poteto-agent` subagents of the lead developer | The tasks that the lead developer hands them, on the models in `.claude/rules/pstack-models.md`. |
| QA reviewer | A fresh cloud session, one for each review round | A pass or a fail on one pull request. |

The lead developer and the QA reviewer never share a session. Kevin starts the QA session. The lead developer does not start it, so the developer cannot brief it.

## Method

Work in checkpoint sprints. Inside a sprint, use spec first, then test first, then small tickets.

### Checkpoint sprints

A sprint has no fixed length. It ends at a checkpoint: a build that does something new that Kevin can use.

1. Kevin and the lead developer plan the sprint. They write the checkpoint as a few sentences about what the app does at the end, from the user's side.
2. The sprint is a GitHub milestone named `Checkpoint <n>: <short goal>`. The checkpoint text is the milestone description. Every ticket in the sprint belongs to the milestone.
3. Before the sprint closes, the lead developer reviews the checkpoint's code and refactors it, so that tech debt stays low. Kevin made this a standing step on 2026-12-11. The review checks the code against [the code structure rule](../../.claude/rules/code-structure.md), removes duplication and dead code, and files what it cannot fix as issues in the next milestone. The refactor lands as its own pull request and goes through the QA round like any other.
4. The sprint ends when every ticket in the milestone is closed, the review and refactor have merged, and the checkpoint build is on Kevin's phone.
5. Kevin lives with the build for a few days. He files what he finds as issues.
6. Kevin plans the next sprint from what he found and from the checkpoint plan in the v1 product requirements.

The team uses no estimates and no velocity. The checkpoint says when a sprint is done.

### Inside a sprint

1. Kevin sets the ticket order inside the milestone.
2. For work larger than one pull request, the lead developer runs `/wayfinder` and writes a map and a spec under `.scratch/<effort>/`. Kevin approves the spec before any ticket starts.
3. Each ticket states its acceptance criteria as behavior a user or a test can observe.
4. The lead developer writes a failing test for each criterion, then the code that passes it. A test that needs a phone or an emulator runs on the laptop, because a cloud session has no emulator. The ticket says which tests those are.
5. One ticket gives one pull request.

## Branching

Use two long-lived branches. Kevin changed the branching to this model on 2026-12-11.

- `dev` is where all work lands, by pull request with a passing `checks` workflow. It is the default branch.
- `master` is the release branch. It takes only a pull request from `dev`. Kevin approves that merge, and the deploy pipeline releases from `master`.
- Nobody pushes to `dev` or `master` directly, and nobody force-pushes them.
- When a ticket needs its own branch, name it `claude/<ticket-number>-<slug>`, open the pull request into `dev`, and delete the branch when it merges. A cloud session whose branch the platform assigns uses that branch name.
- Merge into `dev` with squash, so `dev` gets one commit for each ticket. Merge `dev` into `master` with a merge commit, so both branches hold the same commits.
- GitHub holds at most 10 work branches besides `dev` and `master`, so several sessions can build at once. Kevin raised the cap from 3 on 2026-12-12. GitHub deletes a branch when its pull request merges. A session deletes its own branch when its pull request is abandoned. No finished branch stays on GitHub.
- The repository setting **Automatically delete head branches** removes a branch when its pull request merges. A cloud session cannot delete a branch itself, so it asks Kevin to delete an abandoned one.

The `protect-dev-master` ruleset requires a pull request and a passing `checks` workflow on `dev` and `master`, and blocks force-pushes and deletion. GitHub does not enforce it while the private repository is on GitHub Free. Until then, the `direct-push` workflow fails on any commit on `dev` or `master` that did not come through a merged pull request.

## Review rules

Every change merges through a pull request. Docs count as a change.

Kevin ruled on 2026-12-11 that a CI pass is enough to merge into `dev`.

- Into `dev`: the lead developer merges once the `checks` workflow passes at the head commit. A QA round still runs on sprint pull requests, and a `QA: fail` blocks the merge.
- Into `master`: Kevin approves every merge.

### The QA round

Kevin starts a fresh cloud session with a fixed QA prompt and the pull request number. After approval, the prompt goes in `docs/qa-review.md`, so every round uses the same words.

The QA session reads these:

- The pull request title, body, and diff.
- The CI results.
- The ticket that the pull request links, for the acceptance criteria.
- The repository at the head commit, including `CLAUDE.md` and the rules it names.

The QA session does not read the lead developer's transcript, subagent reports, or `.scratch/` notes other than the linked spec. Nobody briefs it.

The QA session does these checks:

1. It checks out the head commit and runs the tests and `python tools/checks/repo_check.py` itself. It does not trust the CI summary alone.
2. It checks each acceptance criterion against a test or a manual step that it runs.
3. It tries the cases the diff does not test, such as empty input, a lost adapter connection, or a denied permission.
4. It checks the `CLAUDE.md` rules, such as no comments in code and no keys in the diff.
5. It posts one pull request review with the `COMMENT` event. The first line is `QA: pass` or `QA: fail`, then the head commit, then each finding with a file and a line.

A QA session cannot approve the pull request on GitHub. Every session acts as Kevin's GitHub account, and GitHub does not let an author approve their own pull request. The review comment is the record.

On a fail, the lead developer pushes fixes and Kevin starts a new QA session. A new session is required, because a session that saw the first round knows the developer's answers. Kevin ruled on 2026-12-11 that a ticket keeps going after failed rounds: the lead developer fixes, a new QA session reviews, and the pull request merges into `dev` once QA passes and CI is green. Kevin still decides when a ticket should be split, have its criteria changed, or be dropped.

### Later, if the manual step costs too much

Two levers can follow once the loop works:

- A scheduled task that starts the QA session when a pull request opens, so Kevin does not start it by hand.
- A CI job that reads the latest QA review and fails when it is not `QA: pass` at the head commit. The ruleset can then require that job, and the merge rule no longer depends on Kevin reading the comment.

## Definition of done

A ticket is done when every item holds:

- Each acceptance criterion has a test, and the test passes. A test that needs a device ran on the laptop, and the pull request says so.
- `python tools/checks/repo_check.py` passes.
- The code has no comments, checked with `/no-comments`. `/deslop` ran before the commit.
- A durable fact or decision that the ticket made is written in `docs/`.
- The QA verdict at the head commit is a pass.
- The lead developer merged the pull request into `dev` once QA passed and CI was green, and the ticket is closed.

## Tracker

Use GitHub Issues for tickets. Keep wayfinder maps and specs in `.scratch/`.

| Need | GitHub Issues | Markdown in `.scratch/` |
| --- | --- | --- |
| Kevin sets priorities from a phone | Yes, in the GitHub app. | Kevin edits files in git. |
| A pull request closes its ticket | Yes, with `Closes #<number>`. | No. Someone edits the `Status:` line. |
| The QA session finds the acceptance criteria | Linked from the pull request. | The developer must name the path. |
| A cloud session reads and writes tickets | Yes, with `gh api`. | Yes. |
| Wayfinder works without changes | No. | Yes. |

The issues are private, like the code. A ticket still holds no personal data, no device logs, and no keys.

After approval, `.claude/skills/issue-tracker.md` changes to say that tickets are GitHub Issues and that maps and specs stay in `.scratch/`.

## What this proposal does not decide

- Where decisions are recorded. That is its own row in the open decisions.
- Whether `@claude` runs in issues and pull requests. That is its own row, and the QA round does not need it.

## What changes after approval

1. Done on 2026-12-11. Record the decision under "Decided" in the open decisions, and remove the first row and the tracker row.
2. Done on 2026-12-11, but not enforced on GitHub Free for a private repository. The `direct-push` workflow stands in. See issue #2.
3. Done. `docs/qa-review.md` holds the QA prompt.
4. Update `.claude/skills/issue-tracker.md` and the "How we build" section of `CLAUDE.md`. Both are done.
