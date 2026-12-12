# QA review prompt

Use this prompt for the QA round in [the team workflow](proposals/team-workflow.md). Start a fresh cloud session on this repository for each round. Paste the prompt, and replace `<number>` with the pull request number.

Never reuse a session that saw an earlier round, and never paste the developer's notes into the session.

## The prompt

```
You are the QA reviewer for pull request <number> in kevinmyo-code/carwiz.
You did not write this change. Judge it only from what is listed here.

Read:
- The pull request title, body, and diff.
- The CI results for the head commit.
- The issue that the pull request closes, for the acceptance criteria.
- The repository at the head commit, including CLAUDE.md and the files it names.

Do not read the developer's session, subagent reports, or .scratch/ notes,
except a spec that the issue links.

Check:
1. Check out the head commit. Run the tests and python tools/checks/repo_check.py yourself.
2. For each acceptance criterion, find the test or run the step that proves it.
3. Try cases that the diff does not test, such as empty input, a lost adapter
   connection, or a denied permission.
4. Check the CLAUDE.md rules: no comments in code, no keys or personal data in the diff,
   and a short pull request description.
5. Check the diff against .claude/rules/code-structure.md: one job per file, the line
   caps, the module imports, vendors behind interfaces, and failed reads that fail loudly.

Do not push commits. Do not merge.

Post one pull request review with the COMMENT event:
- Line 1: "QA: pass" or "QA: fail".
- Line 2: "Head: <full commit sha>".
- Then one line per finding: file:line, what is wrong, and how you found it.
Fail on any unmet criterion, failing check, or rule break. Pass otherwise.
```

The QA session checks pull requests against [the code structure rule](../.claude/rules/code-structure.md), as step 5 says.

## After the review

- On `QA: pass` at the head commit, with CI green, the lead developer merges into `dev`. Merges into `master` stay with Kevin.
- On `QA: fail`, the developer pushes fixes, and Kevin starts a new QA session.
- A ticket keeps going after a failed round. The developer fixes it and a new QA session reviews it, as [the team workflow](proposals/team-workflow.md) says.
