# Code structure

Kevin asked for this rule on 2026-12-11, so that carwiz never grows a file like LEGION's 5,803-line `CascadeSession.kt`. The line caps and the module table are proposed. Kevin may change them. Lines marked (checked) fail `python tools/checks/repo_check.py` and CI.

## Size

- Give each file one job, and name the file after that job.
- Soft cap, proposed: 400 lines per source file. Over it, split the file, or say in the pull request why it stays whole.
- Hard cap, proposed: 800 lines per `.kt`, `.kts`, `.swift`, `.py`, or `.rb` file (checked). Vendored files under `.claude/` and data files such as CSV are exempt. Build output is untracked, so it is never checked.
- Give each function one job. A function that needs a section label is two functions.
- Name a thing for what it means. Do not use the catch-all words `Manager`, `Helper`, `Util`, or `Session`, or their plurals, as a word in a `.kt` or `.rb` class, object, interface, module, or file name (checked). A longer word such as `Utilization` passes. A vendor's own term, such as ONNX Runtime's `OrtSession`, goes in `CATCH_ALL_NAMES_ALLOWED` in `repo_check.py`, under its file path, with its reason.

## Modules and the dependency rule

| Module | Holds | May import from carwiz |
| --- | --- | --- |
| `shared/model` | Domain types. | Nothing. |
| `shared/obd` | The OBD and ELM327 protocol. It reaches the adapter only through `ByteLink`. | `shared/model` |
| `shared/garage` | The user's cars, their scans, and what the scans say about each car's health. | `shared/model`, `shared/obd`, because a scan holds the codes and readiness that `shared/obd` reads. |
| `shared/voice` | Calling Otto: the call coordinator and its one-job parts. See [the voice module layout](../../docs/architecture.md#voice-module-layout-checkpoint-2). It reaches the car's data only through its own `CarTools` port, not by importing `shared/obd` or `shared/garage`. | `shared/model` |
| `shared/gemini` | The Gemini adapters for the `shared/voice` ports. It reaches the network only through `GeminiStream` and `LiveSockets`, which each app implements. | `shared/model`, `shared/voice` |
| `shared/ios` | iOS platform glue and the `OttoShared` framework. iOS targets only. | `shared/model`, `shared/voice`, `shared/gemini` |
| `androidApp` | UI and Android platform glue. No protocol or domain logic. | Any shared module. |

- Dependencies point inward. `androidApp` depends on `shared/*`. No shared module depends on `androidApp` (checked).
- Shared common code imports no Android or vendor SDK package (checked). The list is `PLATFORM_IMPORTS` in `repo_check.py`.
- A shared module imports only itself and the modules in the table (checked). A new module gets `shared/model`. To widen it, edit `SHARED_MAY_IMPORT` in `repo_check.py` in the same pull request and say why.
- The code in `shared/<module>` declares the package `app.otto.<module>` or a package under it (checked). The import check reads the module from the third part of an imported name, so `shared/gemini` uses `app.otto.gemini`, not `app.otto.voice.gemini`.

## Ports and adapters

- Reach Bluetooth, speech, the language model, and the backend only through an interface that shared code owns, as `shared/obd` does with `ByteLink`.
- Put the vendor or platform class behind that interface, in platform code or a thin adapter.
- Parse vendor data into domain types inside the adapter. No vendor type crosses the interface. See [Boundary Discipline](../skills/principle-boundary-discipline/SKILL.md).
- Change one vendor, touch one adapter. If a change in one module forces edits in an unrelated module, fix the boundary.

## Do and do not

- Write no comments in `.kt`, `.kts`, or `.rb` source (checked). A comment that records a constraint the code cannot express starts with `CONSTRAINT:` and the reason. The marker is `KEPT_COMMENT_MARKER` in `repo_check.py`. A `#!` shebang that starts the file passes, and so does a magic comment that Ruby itself honours, such as `# frozen_string_literal: true`. Ruby's parser decides which comments are magic, not a pattern in the check. Generated files in `GENERATED_SOURCE` are exempt. Ruby's own parser reads `.rb` files, so the check needs `ruby` on PATH.
- Keep each piece of knowledge in one place: a code table, a timeout, a prompt, a command string. Do not copy it into a second file.
- Build a feature as a thin slice that runs end to end first, such as adapter to domain to screen. Then widen it. Do not finish one layer before the next layer exists.
- Fail loudly and early. A failed read returns an error value or throws. It never returns an empty result that reads as "no problems". Do not swallow an exception or return a default that hides a failure. See [Fix Root Causes](../skills/principle-fix-root-causes/SKILL.md) and [Type System Discipline](../skills/principle-type-system-discipline/SKILL.md).
- Leave no broken window. Fix a failing test, a warning, or a rule break in code you touch. If you cannot fix it in this pull request, open an issue and link it. Do not exempt a file from a check to get CI green.
- Test at the boundaries. Test each part through its public interface. Give each interface a fake in `commonTest`, and test the logic against the fake. See [Test Behavior, Not Implementation](../skills/principle-test-behavior-not-implementation/SKILL.md).
- Encode branching domain rules in a type or a table, not in scattered conditionals. See [Model the Domain](../skills/principle-model-the-domain/SKILL.md).
- When a rule here keeps getting broken, add it to `repo_check.py`. See [Encode Lessons in Structure](../skills/principle-encode-lessons-in-structure/SKILL.md).
