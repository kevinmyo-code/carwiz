# Pull request style

Owner ruling 2026-12-11: pull request descriptions stay short. This rule overrides the 40-line PR body in pstack's `poteto-mode` and `worker.md`.

- Keep the body under 100 words and 15 lines, not counting the attribution lines.
- Use these headings, and drop any that would be empty: `## Why`, `## What changed`, `## Not done yet`.
- Give `Why` one or two sentences.
- Give each item in `What changed` one line that names the file.
- Add `## Tradeoffs` only for a rejected option that a reviewer would ask about, in one line.
- Leave out verification that CI already shows.
- Put long evidence in a file or a PR comment, and link to it.
