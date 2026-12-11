# Midnight AI review

This is analysis only. Nothing was copied into carwiz, and neither source repository was changed.

- Midnight AI: `kevinmyo-code/midnight-ai-backup`, commit `108b440cf2ce2febec5757f9546f7bf8f34e9dab` (2026-10-10).
- LEGION: `kevinmyo-code/legion`, branch `dev`, commit `d5d0cd88624362a5f477b20ce9f568bd6b8531d3`, the same commit that `docs/legion-reuse.md` in carwiz cites.

LEGION was seeded from Midnight AI on 2026-07-31 (`memory/MEMORY.md`). `ObdTransport.kt` and `Elm327Io.kt` are byte-identical in both repositories. Where both repositories hold a part, LEGION's copy is newer, so the Midnight verdicts below point to LEGION. No test was run: this session has no Android SDK. Code facts are traced by reading.

## Midnight AI, part by part

| Part | Where | Verdict | Why |
| --- | --- | --- | --- |
| Byte links (RFCOMM, TCP, BLE) and ELM327 framing | `vehicle/ObdTransport.kt`, `vehicle/BleTransport.kt`, `vehicle/Elm327Io.kt` | skip | LEGION has the same code plus a fix for a silent BLE disconnect. The design is the `InputStream` link with a 20 ms poll that the transport recommendation replaces. |
| Connection manager | `vehicle/ObdBluetoothManager.kt` | adapt the rules only | A global `object` with Android imports. Keep the handshake order and the `ATPC`, `ATSP0`, `0100` re-init after repeated failed reads. That fix (bug B32) was never proven on a drive. |
| Reply parser and PIDs | `vehicle/ObdResponseParser.kt` | skip, take LEGION's | Mode 03 ignores the code-count byte on CAN, so `43 01 01 33` (one code, P0133) decodes as P0101. All DTC tests use the ISO 9141 shape. LEGION fixed this on 2026-11-15. |
| Code meanings | `vehicle/DtcDescriptions.kt`, `assets/dtc_descriptions_seed.json` | skip | 128 hand-written entries with no source or license. Model answers are cached to disk and later read back as fact. #22 needs LEGION's MIT list. |
| VIN and recalls | `vehicle/VinDecoder.kt` | adapt | Calls the NHTSA vPIC and recalls services that v1 needs. Needs a multiplatform HTTP client instead of `HttpURLConnection` and `org.json`. |
| Telemetry recorder | `vehicle/TelemetryRecorder.kt` | skip | Out of v1 scope. It stores latitude and longitude on every sample. A PID that fails 3 times is never polled again in that process (traced). No tests. |
| Fake adapter tests | `tools/elm327_xj_sim/`, `app/src/test/.../vehicle/ObdPipelineSimTest.kt` | adapt | A fake ELM327 on a loopback socket drives the real framing and parser. Its only profile is ISO 9141-2. Add CAN, two-ECU, and clone replies. |
| Voice session | `service/GeminiLiveSession.kt` | skip | Gemini Live speech-to-speech is ruled out. 1,337 lines, no tests. |
| Prompt split | `ai/AriaBrain.kt` | adapt the idea | A base prompt cached for 2 minutes plus fresh context for each call. The fresh context (codes, location, memories) is appended to the system prompt, so the prefix changes on every call. |
| Tool box | `service/LiveToolbox.kt`, `service/EngineTools.kt` | skip | 49 car tools and 16 personal tools in one list. `get_codes` says "No codes stored - everything's clear." when the read fails. |
| Sub-agent loop | `ai/SubAgent.kt`, `vehicle/DiagnosticAgent.kt` | skip, keep one prompt text | Up to 4 model calls in a 30 s budget is too slow for a turn. The API key goes in the URL query. `URGENCY_CALIBRATION` is worth adapting. |
| Memory | `ai/MemoryConsolidator.kt`, `ai/AriaBrain.kt`, `data/local/CompanionMemory.kt` | adapt | Distills each call into scored rows per car, after the call. No open-issue state, no screen to view or delete one item, and an embedding column that nothing reads. |

## What to adapt from Midnight AI

- **Read results.** `dtcCodes` returns an empty list for `NO DATA`, `UNABLE`, and a blank reply. The same mix-up caused the badge flicker in bug B29 and the false all-clear in `get_codes`. LEGION added `isValidDtcReply` beside the list, so each caller must remember to check it. In carwiz, return a sealed result: codes, no codes, or read failed (#21).
- **Pending and permanent codes.** Neither repository sends mode 07 or mode 0A. #21 needs both.
- **Re-init after silence.** Count `NO DATA` and the other ELM327 errors as a failed read, not only a blank reply. Then close and reopen the protocol. Prove it with the fake adapter before a car test (#20).
- **Readiness decode.** `readiness()` decodes PID 01 01 and has tests. It fits the readiness monitors in #21.
- **Memory.** The post-call distill fits Otto's memory. Change three things. Add an open or resolved state to each car issue. Keep raw turns for upload, because the consolidator deletes them. Drop the `relationship` category (Checkpoint 2).
- **Urgency text.** `URGENCY_CALIBRATION` in `vehicle/DiagnosticAgent.kt` limits "stop driving" to a flashing check-engine light, overheating, oil pressure, charging, brakes, and steering. It is a draft for Otto's prompt. The safety limits decision must approve it first.

## LEGION voice cascade and transports

Kevin asked whether LEGION's phone cascade can be reused. Its loop is `service/cascade/`: 127 files and 27,135 lines. `CascadeSession.kt` alone has 5,803 lines with Android imports. Reuse the small, platform-free pieces and the evidence, not the session.

| Part | Where in LEGION | Verdict | Why | carwiz landing |
| --- | --- | --- | --- | --- |
| Streaming STT | `service/cascade/StreamingGeminiStt.kt`, `LiveSttWire.kt` | adapt | Streams the turn to `gemini-3.5-transcribe-live` over a WebSocket, with named failure reasons. Android and `org.json` imports. The vendor is still open. | Checkpoint 2 |
| End of turn (Silero, Smart Turn) | `service/turn/EndOfTurnPolicy.kt`, `TurnTaker.kt`, `assets/turn/` | adapt | The policy is pure Kotlin with unit tests. Models are MIT and BSD-2. ONNX Runtime adds about 34 MB of native code. | Checkpoint 2 |
| Early think | `service/cascade/Speculation.kt` | adapt later | Drafts an answer at a likely end of turn and keeps it only when the final words match. Up to 3 extra model calls per turn. | After the first Checkpoint 2 timing |
| Barge-in | `service/turn/BargeInGate.kt`, ADR 0064 | adapt | Pure Kotlin gate, tuned on a test phone with logs: 8 of 16 windows, a learned echo floor, and a stop after two self-interrupts. Off on car Bluetooth. Needs call audio mode. | Checkpoint 2 |
| Explicit prompt cache | `service/cascade/ContextCacheStore.kt` | adapt | Platform-free and testable. A turn never waits for the cache. Gemini-specific, and a 5-tool prompt may be under Gemini's minimum cache size (not checked). | Checkpoint 2, once the model vendor is chosen |
| TTS, Cartesia included | `service/cascade/CartesiaTts.kt`, `CloudSpeech.kt`, `SentenceSplitter.kt` | adapt | Speaks sentence by sentence and falls back to Gemini TTS on failure. Cartesia speaks ASCII text only and was added 2026-12-07, so little field data exists. Its key is typed into the phone, which carwiz forbids. | Checkpoint 2, with keys from the backend |
| First-sound CI gate | `.github/workflows/gates.yml`, `app/src/test/.../FirstSoundBench.kt`, `tools/first_sound_gate.py` | reuse the method | A deterministic JVM bench with a committed baseline and a 50 ms margin. It times the acknowledgement clip, not the answer. | Checkpoint 2 CI |
| Turn timing marks | `service/cascade/TurnTiming.kt`, `TurnTimingMarks.kt` | adapt | `TurnTiming.kt` has no platform imports. `TurnTimingMarks.kt` needs an Android `Context`. The voice turn record needs a time for each stage. | Checkpoint 2 |
| Run the obvious read first | ADR 0105, `service/cascade/RouterReads.kt` | reuse the rule | Code runs the read before the model is called. This matches Otto reading codes before the user speaks. | Checkpoint 2 |
| BLE transport | `vehicle/BleTransport.kt` | adapt | Has the UUID ladder, MTU-sized writes, and EOF on disconnect. It uses blocking latches and the pre-Android 13 GATT write API. No on-device BLE run was found in either repository's docs. | #19 |
| TCP transport | `vehicle/ObdTransport.kt` (`TcpTransport`) | reuse the idea | Links to an emulator at `10.0.2.2:35000` and has no product use. Keep it for tests only. | #20 tests |
| Adapter setup and replies | `vehicle/diag/ElmSetup.kt`, `ElmReply.kt`, `vehicle/ObdResponseParser.kt` | adapt | Handles CAN count bytes and treats missing optional commands as capability flags. CAN mode is a global `@Volatile var canLink`. Move it into the parse input. | #20, #21 |

## Lessons for Otto

- **A failed read must never sound like a clean car.** Midnight AI did this on screen and by voice. Make it impossible in the type.
- **Prompt growth.** Midnight AI's own doc puts the base prompt at about 500 tokens, but it declares 65 tools. LEGION measured 16,600 prompt tokens and 24 tools per turn. Keep Otto's fixed prompt and about five tools. Put per-call context after the fixed prefix.
- **The gate measures the acknowledgement.** LEGION's first-sound gate passes when a recorded clip starts. Kevin should say whether carwiz's latency target counts "Otto here!" or Otto's first real word. LEGION measured the first real sentence at 3.2 s to 4.5 s after the end of a turn (ADR 0105).
- **Radio contention.** Polling fast PIDs stuttered Bluetooth music on the head unit (Midnight `CLAUDE.md` section 12). Measure on phones before live gauges ship.
- **Record device results from what the tester said.** Midnight AI's hardware log once listed two "confirmed working" items that the tester never reported (`memory/library/lessons.md`, L6).
- **No measured numbers in Midnight AI.** Its "about 2 s latency" is stated, not measured. LEGION's numbers stay the only baseline.
- **Every port is a rewrite.** Both repositories carry heavy comments: 284 of 734 lines in `ObdBluetoothManager.kt` are comment lines. Under carwiz's no-comments rule, carry the reasons into names and tests.
