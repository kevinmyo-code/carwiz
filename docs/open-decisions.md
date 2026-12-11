# Open decisions

Every row is a choice that the owner has not made. An agent can research a row and recommend an answer. Only the owner settles one.

When a decision is made, remove its row and record the decision where the team workflow says decisions go. Until that workflow exists, add a dated line under "Decided" at the bottom of this page.

The "What is known" column carries a label where the fact was not checked for this repository.

## Decide before any app code

| Decision | Why it comes first | What is known |
| --- | --- | --- |
| Where decisions are recorded | A cloud session keeps no memory, so a decision that is not in the repository is lost. | Not chosen. LEGION used numbered decision records under `docs/adr/`. [A recommendation](recommendations/decision-records.md) waits for Kevin. |
| Where vendor API keys live | A key that ships inside a store app can be extracted. | LEGION bakes keys from `local.properties` into the build. That is acceptable for a sideloaded personal app and not for a store app. A backend that holds the keys is the usual answer. [A recommendation](recommendations/vendor-api-keys.md) waits for Kevin. |

## Decide before the first feature

| Decision | What is known |
| --- | --- |
| Backend | Not chosen. Candidates for its job: accounts, sync of vehicle history, key custody, and caching of recall and VIN lookups. LEGION runs Django on Cloud Run with Supabase Postgres. |
| Voice stack | LEGION uses a cascade: streaming speech-to-text, a text model, then text-to-speech. LEGION's vendor choices and latency targets are LEGION's rulings. Decide them again here. |
| Data sources | From general knowledge, not checked: the US NHTSA publishes free VIN decode and recall lookups. LEGION ships an MIT-licensed list of generic trouble codes. Manufacturer-specific codes and repair guidance need a licensed source. Markets outside the US need their own recall source. |
| Account and vehicle model | A household and a fleet both hold several cars and several people. The sharing rules are not designed. |
| Safety limits | The agent gives repair advice and can clear trouble codes. The product needs rules for what the agent refuses, what it warns about, and what it does while the car is moving. |
| Privacy | A VIN, a location, and telemetry are personal data. A privacy policy and a data retention rule are needed before any beta. |

## Decide before launch

| Decision | What is known |
| --- | --- |
| Package id and name check | The app is named Otto. Before the first public release, run a trademark search on the name. The Android application id and the iOS bundle id cannot change after the first store release. |
| Business model and price | Not discussed. |
| Store accounts | A Google Play developer account and an Apple developer account are needed. An iOS build needs a Mac. |
| Repository visibility and license | The repository is public with no license, so all rights are reserved. It goes private before launch. |

## Cloud agent tooling

| Decision | What is known |
| --- | --- |
| Branch protection on `dev` and `master` | Today a ruleset blocks force-pushes and deletion on the default branch only. The decided [team workflow](proposals/team-workflow.md) requires a pull request and the `checks` workflow on both. The ruleset change is not made yet. |
| `@claude` in issues and pull requests | The Claude GitHub Action is not installed. It needs an API key or an OAuth token stored as a repository secret. |
| Android toolchain in cloud sessions | No setup script exists yet, because there is no Android project. The guide lists what the script must do. |

## Decided

- 2026-12-10. The working name is carwiz. Android ships before iOS. The repository is public during setup.
- 2026-12-11. Agents work the pstack way, and code carries no comments. pstack is vendored so that cloud sessions have it.
- 2026-12-11. The team workflow is [the team workflow proposal](proposals/team-workflow.md), approved the same day. Kevin then changed the method to checkpoint sprints: each sprint ends at a build he lives with for a few days before he plans the next one. It sets the roles, the method, trunk-based branching, an independent QA round before every merge, the definition of done, and GitHub Issues as the tracker. Kevin merges every pull request. Later that day Kevin replaced trunk-based branching with `dev` and `master`.
- 2026-12-11. iOS strategy: a shared Kotlin Multiplatform core with Compose screens on Android. The iPhone app comes later, with SwiftUI screens. See [the iOS recommendation](recommendations/ios-strategy.md).
- 2026-12-11. OBD adapter transport: Bluetooth Low Energy is the main transport on both phones, and it supports cheap ELM327 BLE clones. Classic Bluetooth is an Android-only fallback. The app recommends OBDLink adapters. See [the transport recommendation](recommendations/obd-adapter-transport.md).
- 2026-12-11. The app and its voice agent are named Otto. The repository keeps the name carwiz. A trademark search on Otto is still needed before the public launch.
