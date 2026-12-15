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

The app bundles two ONNX models in `androidApp/src/main/assets/turn/`. Their license texts ship in the same folder, so they are inside the APK.

| File | Bytes | SHA-256 | Source | License |
| --- | --- | --- | --- | --- |
| `silero_vad_v6_2.onnx` | 2,327,524 | `1a153a22f4509e292a94e67d6f9b85e8deb25b4988682b7e174c65279d8788e3` | Silero VAD v6.2, `src/silero_vad/data/silero_vad.onnx` in github.com/snakers4/silero-vad at tag `v6.2.3` | MIT, Copyright (c) 2020-present Silero Team. See [the license](androidApp/src/main/assets/turn/LICENSE-silero-vad.txt). |
| `smart-turn-v3.2-cpu.onnx` | 8,679,182 | `2bb026316b14a660486a75b1733cd3fbab8c2fd0314dc9af7be49f8cca967e4f` | Pipecat Smart Turn v3.2, the int8 CPU build, huggingface.co/pipecat-ai/smart-turn-v3 | BSD 2-Clause, Copyright (c) 2024-2025 Daily. See [the license](androidApp/src/main/assets/turn/LICENSE-smart-turn.txt). |

- Smart Turn v3 is built on the encoder of OpenAI's Whisper Tiny, which is MIT licensed. See [the Whisper license](androidApp/src/main/assets/turn/LICENSE-whisper.txt).
- `voice/onnx/WhisperLogMel.kt` computes the same features as Hugging Face's `WhisperFeatureExtractor` (Apache-2.0). The code is a port of LEGION's `WhisperLogMel.kt`, which was written from the documented algorithm, not copied from the transformers source.
- ONNX Runtime runs both models. It comes from Maven Central as `com.microsoft.onnxruntime:onnxruntime-android` 1.31.0, under the MIT license, Copyright (c) Microsoft Corporation.
- The test vectors in `androidApp/src/test/resources/turn/` are synthetic tones, not recorded voices. LEGION's `tools/turn/make_turn_golden.py` wrote them at LEGION commit `d5d0cd88624362a5f477b20ce9f568bd6b8531d3`.

## Barlow fonts

The app bundles six font files of Barlow Condensed and Barlow Semi Condensed, as font resources in `androidApp/src/main/res/font/`. The Cluster design spec in `docs/design/cluster.md` lists the weights.

| File | Upstream file | Bytes | SHA-256 |
| --- | --- | --- | --- |
| `barlow_condensed_medium.ttf` | `BarlowCondensed-Medium.ttf` | 160,868 | `ec9eb41e2eb21a78bb645498455664d4d97f2374e60430b5f094e71d43c26a0f` |
| `barlow_condensed_semibold.ttf` | `BarlowCondensed-SemiBold.ttf` | 166,692 | `0dae49e31a5dd598184b8ed18ed877f9280e07c4cc3fa7c2cad25a5e7d8a3ad4` |
| `barlow_condensed_bold.ttf` | `BarlowCondensed-Bold.ttf` | 166,928 | `e4fd0ebbc8b4346229f5c409f34e052b5e0d7fbcb7a7c4c30f7c5d334b4953b2` |
| `barlow_semi_condensed_regular.ttf` | `BarlowSemiCondensed-Regular.ttf` | 164,164 | `306af31a1a6c51cc9221a9da54948777828f9c397e3a78603a58ca8af5d15472` |
| `barlow_semi_condensed_medium.ttf` | `BarlowSemiCondensed-Medium.ttf` | 163,992 | `ef5c39de3ac1764a24c7495098672ccc034e39679ccd65d76eed752da59e11e1` |
| `barlow_semi_condensed_semibold.ttf` | `BarlowSemiCondensed-SemiBold.ttf` | 168,500 | `5358c566b2039988c68b4ea2af05270da055110a5d23fbd686d5a11fbecf4e03` |

- Source: the Barlow project, github.com/jpt/barlow, release 1.422 of 2019-07-16, tag commit `697600fcece1685b0ba409eb82868546def9a84e`, the static TrueType files in `fonts/ttf/`.
- License: SIL Open Font License 1.1, Copyright 2017 The Barlow Project Authors (https://github.com/jpt/barlow). The license text is `OFL.txt` from the same tag. It ships in `androidApp/src/main/assets/fonts/LICENSE-barlow-ofl.txt`, so it is inside the APK.
- Changes: none. carwiz renames each file to an Android resource name and uses it as released.
- The iPhone app bundles the same files and the license text. `iosApp/project.yml` lists them.

## Newsreader font

The app bundles one font file of Newsreader, as a font resource in `androidApp/src/main/res/font/`. It sets Otto's lines, the `speech` style in the Cluster design spec in `docs/design/cluster.md`.

| File | Upstream file | Bytes | SHA-256 |
| --- | --- | --- | --- |
| `newsreader_16pt_regular.ttf` | `Newsreader16pt-Regular.ttf` | 121,824 | `0636887c9f72f77ce188f0b31029be58e65adae5a47e6d2887ad5020c2c75036` |

- Source: the Newsreader project by Production Type, github.com/productiontype/Newsreader, commit `cfcb4f7af0e52c25e8df2a2431814c8e5fe2e155`, the static TrueType file in `fonts/static/ttf/`. It is the 16 pt optical size, version 1.003.
- License: SIL Open Font License 1.1, Copyright 2020 The Newsreader Project Authors (http://github.com/productiontype/Newsreader). The license text is `OFL.txt` from the same commit. It ships in `androidApp/src/main/assets/fonts/LICENSE-newsreader-ofl.txt`, so it is inside the APK. Android allows only font files in `res/font/`, so the text sits beside the Barlow license instead.
- Changes: none. carwiz renames the file to an Android resource name and uses it as released.
- The iPhone app bundles the same files and the license text. `iosApp/project.yml` lists them.
