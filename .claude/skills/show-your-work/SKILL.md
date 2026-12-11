---
name: show-your-work
description: Before sending a final report, handback or "done", list every claim and tag it checked / traced / reasoned / not done, then re-run any check tagged checked that was not actually run this session. Use before any agent report, when asked "show your work", "how do you know", "did you actually test that", or "what did you verify".
---

# show-your-work

Tags:

| tag | means | evidence to cite |
|---|---|---|
| checked | ran it, saw the output this session (built, tested, on-device are kinds of checked) | command + result, CI run id + SHA, file:line read |
| traced | followed the code path by reading, nothing ran | file:line chain |
| reasoned | inferred, not read or run | the reasoning, one line |
| not done | asked for or implied, not done | why, and who owes it |

## Steps

1. Draft the report. Pull out every non-trivial claim (built, passes, fixed, live, matches, no change elsewhere, X is the cause).
2. Tag each one. Be strict: "tests pass" from memory of an earlier run on a different SHA is not checked.
3. For each `checked` claim, find the tool call in this session that proves it. None found: re-run it now if it is cheap (one test class or file, a read, a grep, a CI run lookup). If it is not cheap (a full suite, a build, anything against production), downgrade the tag to traced / reasoned and say so. Never run a full suite to satisfy this.
4. Anything in the brief with no claim: add it as `not done`.
5. In the report, put the tag after each claim, e.g. `- CI green on 1a2b3c4d (checks run 4499) [checked]`. Unpushed work is not tested.
6. If a re-check fails, fix the claim first, state the correction plainly at the top.
