# Open decisions

Every row is a choice that the owner has not made. An agent can research a row and recommend an answer. Only the owner settles one.

When a decision is made, remove its row and record the decision where the team workflow says decisions go. Until that workflow exists, add a dated line under "Decided" at the bottom of this page.

The "What is known" column carries a label where the fact was not checked for this repository.

## Decide before any app code

| Decision | Why it comes first | What is known |
| --- | --- | --- |
| Team workflow and management style | Every later task follows it. It covers the method (agile, test-first, spec-driven), the branching model, the review rules, the definition of done, and the agent roles. | The owner wants a software-as-a-service standard. LEGION's five agent definitions and its rules are a reference, not a default. |
| Tracker | Agents need one place for tickets that a cloud session can read. | The default is local markdown under `.scratch/`, tracked in git. GitHub Issues is the other candidate. |
| Where decisions are recorded | A cloud session keeps no memory, so a decision that is not in the repository is lost. | Not chosen. LEGION used numbered decision records under `docs/adr/`. |
| iOS strategy | The Gradle module layout depends on it, so it must come before the Android scaffold. | The two candidates are a shared Kotlin Multiplatform core with native screens, and two fully native apps. |
| OBD adapter transport | It decides which adapters the product supports, and it shapes the transport layer. | LEGION talks to ELM327 adapters over classic Bluetooth. From general knowledge, not checked: an iOS app cannot open a classic Bluetooth serial link to an adapter outside Apple's accessory program, so iPhone support needs Bluetooth Low Energy or Wi-Fi adapters. Verify this first. |
| Where vendor API keys live | A key that ships inside a store app can be extracted. | LEGION bakes keys from `local.properties` into the build. That is acceptable for a sideloaded personal app and not for a store app. A backend that holds the keys is the usual answer. |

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
| Product name and package id | The name carwiz is a working name. The Android application id and the iOS bundle id cannot change after the first store release. |
| Business model and price | Not discussed. |
| Store accounts | A Google Play developer account and an Apple developer account are needed. An iOS build needs a Mac. |
| Repository visibility and license | The repository is public with no license, so all rights are reserved. It goes private before launch. |

## Cloud agent tooling

| Decision | What is known |
| --- | --- |
| Plugins in cloud sessions | A cloud session does not load the laptop's plugins. The smoke test session had no `pstack` skills. The owner can add plugins to the claude.ai account, or the team can vendor the skills it needs. Neither way is tested. See [the cloud agents guide](cloud-agents.md). |
| Branch protection on `main` | Today a ruleset blocks force-pushes and deletion only. Whether `main` also requires a pull request and a passing check is part of the workflow decision. |
| `@claude` in issues and pull requests | The Claude GitHub Action is not installed. It needs an API key or an OAuth token stored as a repository secret. |
| Android toolchain in cloud sessions | No setup script exists yet, because there is no Android project. The guide lists what the script must do. |

## Decided

- 2026-12-10. The working name is carwiz. Android ships before iOS. The repository is public during setup.
