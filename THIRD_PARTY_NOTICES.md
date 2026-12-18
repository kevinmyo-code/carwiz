# Third-party notices

## Generic trouble code list

- File: `shared/obd/dtc/sae-generic-codes.csv`.
- Source: the English titles in `data/generic/*.yaml` of obdex, github.com/foerbsnavi/OBDex, at commit `9ba1ffa095f3140d9e21b985b322ddea3134bb60`.
- License: CC0 1.0 Universal, a public domain dedication. It allows commercial use in a closed-source app and asks for no attribution. obdex's `LICENSE-DATA` is in [the license file](shared/obd/dtc/LICENSE-obdex-data.txt). obdex's MIT license covers only its tools, and carwiz uses none of them.
- Changes: carwiz keeps the code and the English title of each of the 9,533 generic codes and drops the other fields. `tools/vendor/vendor_obdex_codes.py` writes the file from an obdex clone.
- Coverage: the SAE-controlled code ranges P0, P2, P34, B0, C0, U0, and U3. Manufacturer-controlled codes are not in the list.

obdex says that SAE J2012 itself is copyrighted and that obdex text is written independently. Many obdex titles still match the SAE J2012 titles word for word. Nobody has checked whether SAE can claim rights in these short titles.

The list replaces the MIT-licensed list from github.com/mytrile/obd-trouble-codes, which had many titles shifted by one row. See [the LEGION reuse notes](docs/legion-reuse.md).

## Turn detection models

The app bundles two ONNX models in `androidApp/src/main/assets/turn/`. Their license texts ship in the same folder, so they are inside the APK. The iPhone app bundles the same folder.

| File | Bytes | SHA-256 | Source | License |
| --- | --- | --- | --- | --- |
| `silero_vad_v6_2.onnx` | 2,327,524 | `1a153a22f4509e292a94e67d6f9b85e8deb25b4988682b7e174c65279d8788e3` | Silero VAD v6.2, `src/silero_vad/data/silero_vad.onnx` in github.com/snakers4/silero-vad at tag `v6.2.3` | MIT, Copyright (c) 2020-present Silero Team. See [the license](androidApp/src/main/assets/turn/LICENSE-silero-vad.txt). |
| `smart-turn-v3.2-cpu.onnx` | 8,679,182 | `2bb026316b14a660486a75b1733cd3fbab8c2fd0314dc9af7be49f8cca967e4f` | Pipecat Smart Turn v3.2, the int8 CPU build, huggingface.co/pipecat-ai/smart-turn-v3 | BSD 2-Clause, Copyright (c) 2024-2025 Daily. See [the license](androidApp/src/main/assets/turn/LICENSE-smart-turn.txt). |

- Smart Turn v3 is built on the encoder of OpenAI's Whisper Tiny, which is MIT licensed. See [the Whisper license](androidApp/src/main/assets/turn/LICENSE-whisper.txt).
- `shared/voice`'s `turn/WhisperLogMel.kt` computes the same features as Hugging Face's `WhisperFeatureExtractor` (Apache-2.0). The code is a port of LEGION's `WhisperLogMel.kt`, which was written from the documented algorithm, not copied from the transformers source.
- ONNX Runtime runs both models. It comes from Maven Central as `com.microsoft.onnxruntime:onnxruntime-android` 1.31.0 on Android, and from the Swift package github.com/microsoft/onnxruntime-swift-package-manager on the iPhone, under the MIT license, Copyright (c) Microsoft Corporation.
- The test vectors in `androidApp/src/test/resources/turn/` are synthetic tones, not recorded voices. LEGION's `tools/turn/make_turn_golden.py` wrote them at LEGION commit `d5d0cd88624362a5f477b20ce9f568bd6b8531d3`.

## Red Hat fonts

The app bundles seven font files of Red Hat Display, Red Hat Text, and Red Hat Mono, as font resources in `androidApp/src/main/res/font/`. The Switchboard design spec in `docs/design/switchboard.md` lists the weights.

| File | Upstream file | Bytes | SHA-256 |
| --- | --- | --- | --- |
| `red_hat_display_bold.ttf` | `RedHatDisplay-Bold.ttf` | 93,632 | `bac4990e2845c796ad0cfc47c3121b09df9285858ba841f7eab8bcdea87b74f1` |
| `red_hat_display_extrabold.ttf` | `RedHatDisplay-ExtraBold.ttf` | 92,912 | `ea0a68c25989dd3f303dcb4d6c65d9108952bd68d2637b15b501f6c5eb78fdbf` |
| `red_hat_display_black.ttf` | `RedHatDisplay-Black.ttf` | 92,092 | `0f94e0ccdccb88673b9a04830ca7d7bc64d82a3b90912c51ed5841f5a2ec571b` |
| `red_hat_text_regular.ttf` | `RedHatText-Regular.ttf` | 89,032 | `c0989952929fb6427d7b16999678418d52977aea764e66e51b76f9ca221b71b7` |
| `red_hat_text_medium.ttf` | `RedHatText-Medium.ttf` | 93,856 | `0b97f69684f1d3677f9e7933268e2c5765229ed35bbc18eb90a0f4f75aef83d2` |
| `red_hat_text_bold.ttf` | `RedHatText-Bold.ttf` | 91,460 | `a44ef4b6cfefb2e90d489247cdf3e269744673ebb68b48c89ce9e37041feccb4` |
| `red_hat_mono_bold.ttf` | `RedHatMono-Bold.ttf` | 74,940 | `c53a1dc7f143d698070c85e5893cd058ce551af5fa4002df847eec29aeb26d56` |

- Source: the Red Hat font project, github.com/RedHatOfficial/RedHatFont, tag `5.0.0`, commit `6bb1048a6402b0076ea04f42951ec66263cd1437`, the static TrueType files in `fonts/Proportional/RedHatDisplay/ttf/`, `fonts/Proportional/RedHatText/ttf/`, and `fonts/Mono/RedHatMono/ttf/`. Each file's name table says version 1.030.
- License: SIL Open Font License 1.1, Copyright 2021 The Red Hat Project Authors (https://github.com/RedHatOfficial/RedHatFont). The license text is `OFL.txt` from the same commit. It ships in `androidApp/src/main/assets/fonts/LICENSE-red-hat-ofl.txt`, so it is inside the APK. Android allows only font files in `res/font/`, so the text sits in the assets folder.
- Changes: none. carwiz renames each file to an Android resource name and uses it as released.
- The iPhone app bundles the same files and the license text. `iosApp/project.yml` lists them.
