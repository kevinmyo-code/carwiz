# Third-party notices

## Generic trouble code list

- File: `shared/obd/dtc/sae-generic-codes.csv`.
- Source: the English titles in `data/generic/*.yaml` of obdex, github.com/foerbsnavi/OBDex, at commit `9ba1ffa095f3140d9e21b985b322ddea3134bb60`.
- License: CC0 1.0 Universal, a public domain dedication. It allows commercial use in a closed-source app and asks for no attribution. obdex's `LICENSE-DATA` is in [the license file](shared/obd/dtc/LICENSE-obdex-data.txt). obdex's MIT license covers only its tools, and carwiz uses none of them.
- Changes: carwiz keeps the code and the English title of each of the 9,533 generic codes and drops the other fields. `tools/vendor/vendor_obdex_codes.py` writes the file from an obdex clone.
- Coverage: the SAE-controlled code ranges P0, P2, P34, B0, C0, U0, and U3. Manufacturer-controlled codes are not in the list. The manufacturer trouble code list below covers some of them.

obdex says that SAE J2012 itself is copyrighted and that obdex text is written independently. Many obdex titles still match the SAE J2012 titles word for word. Nobody has checked whether SAE can claim rights in these short titles.

The list replaces the MIT-licensed list from github.com/mytrile/obd-trouble-codes, which had many titles shifted by one row. See [the LEGION reuse notes](docs/legion-reuse.md).

## Manufacturer trouble code list

- File: `shared/obd/dtc/maker-codes.csv`.
- Source: the files `data/source-data/<make>_codes.txt` of dtc-database, github.com/Wal33D/dtc-database, at commit `04c43d72e7db7197658b6f72fe582c5076d9eee8`.
- License: MIT, Copyright (c) 2024 Wal33D (Waleed Judah). The license text is in [the license file](shared/obd/dtc/LICENSE-dtc-database.txt). The MIT license asks that the notice ship with copies of the list. The build compiles the list and this license text into `shared/obd`. Both apps show the license text on the **Open source notices** screen, which opens from the About block in Settings.
- Changes: `tools/vendor/vendor_maker_codes.py` writes the file from a dtc-database clone. It groups the make files into 16 families, such as Ford for the Ford, Lincoln, and Mercury files. It keeps only the manufacturer ranges P1, P30 to P33, B1, B2, C1, C2, U1, and U2, and drops the generic files and `other_codes.txt`, which names no make. Where a family gives one code more than one title, the script treats two titles as one when their words match at a ratio of 0.85 or more, or one starts with the other, and keeps the longer. It joins the titles that still differ with "; or ". The script skips one malformed row, `PP2002` in `audi_codes.txt`. It also drops the rows that one make's file copies from another maker's file, where the code and the words are the same. `chrysler_codes.txt` and 21 rows of `plymouth_codes.txt` copy GM's list, `pontiac_codes.txt` copies Chrysler's, `infiniti_codes.txt` copies Honda's, and 17 rows of `nissan_codes.txt` copy Mazda's. The copies gave a 1998 Jeep's P1281 a GM accelerator pedal title, and gave Nissans Honda's VTEC codes. The script also drops P3000 and P3100 from the Volkswagen family, because they are Toyota hybrid codes.
- Coverage: 2,551 codes, 17 of them with more than one title. Bmw 250, Chrysler 97, Ford 413, Geo 19, Gm 402, Honda 94, Jaguar 163, Kia 76, Mazda 233, Mercedes 32, Mitsubishi 33, Nissan 42, Subaru 93, Suzuki 17, Toyota 59, and Volkswagen 528.

dtc-database does not say where its titles came from. Nobody has checked them against a maker's service manual, and some titles for one code disagree. For example, the Mitsubishi family gives P1791 two different coolant temperature titles. Otto gives a title from this list as the likely meaning, names the public list as its source, and suggests a dealer or a scan tool that reads maker codes to confirm it.

carwiz also keeps its own checked titles in `shared/obd/dtc/checked/`, one CSV file for each make family. They are not part of dtc-database. Each row names the family, the code, the page that was read, and the title. A checked title replaces the dtc-database title for the same code, and `tools/vendor/vendor_maker_codes.py` never touches the folder. See [maker code titles](docs/notes/maker-codes.md).

## Turn detection models

The app bundles three ONNX models in `androidApp/src/main/assets/turn/`. Their license texts ship in the same folder, so they are inside the APK. The iPhone app bundles the same folder.

| File | Bytes | SHA-256 | Source | License |
| --- | --- | --- | --- | --- |
| `silero_vad_v6_2.onnx` | 2,327,524 | `1a153a22f4509e292a94e67d6f9b85e8deb25b4988682b7e174c65279d8788e3` | Silero VAD v6.2, `src/silero_vad/data/silero_vad.onnx` in github.com/snakers4/silero-vad at tag `v6.2.3` | MIT, Copyright (c) 2020-present Silero Team. See [the license](androidApp/src/main/assets/turn/LICENSE-silero-vad.txt). |
| `smart-turn-v3.2-cpu.onnx` | 8,679,182 | `2bb026316b14a660486a75b1733cd3fbab8c2fd0314dc9af7be49f8cca967e4f` | Pipecat Smart Turn v3.2, the int8 CPU build, huggingface.co/pipecat-ai/smart-turn-v3 | BSD 2-Clause, Copyright (c) 2024-2025 Daily. See [the license](androidApp/src/main/assets/turn/LICENSE-smart-turn.txt). |
| `turn-1-mini.step.int8dyn.onnx` | 7,000,932 | `a59a5b627190e7bf52a46dd25026ec8d4d0b01e1b0146643bb39161808c0619e` | turn-1-mini v1 by p99lab, the int8 streaming graph, `onnx/turn-1-mini.step.int8dyn.onnx` in huggingface.co/p99lab/turn-1-mini at commit `d548240397d5449901559eb09f87cdfcad70420e` | Apache-2.0, Copyright 2026 p99lab. See [the license](androidApp/src/main/assets/turn/LICENSE-turn-1-mini.txt) and [the notice](androidApp/src/main/assets/turn/NOTICE-turn-1-mini.txt), which the license says every copy must keep. |

- Smart Turn v3 is built on the encoder of OpenAI's Whisper Tiny, which is MIT licensed. See [the Whisper license](androidApp/src/main/assets/turn/LICENSE-whisper.txt).
- `shared/voice`'s `turn/WhisperLogMel.kt` computes the same features as Hugging Face's `WhisperFeatureExtractor` (Apache-2.0). The code is a port of LEGION's `WhisperLogMel.kt`, which was written from the documented algorithm, not copied from the transformers source.
- ONNX Runtime runs the models. It comes from Maven Central as `com.microsoft.onnxruntime:onnxruntime-android` 1.31.0 on Android, and from the Swift package github.com/microsoft/onnxruntime-swift-package-manager on the iPhone, under the MIT license, Copyright (c) Microsoft Corporation.
- The test vectors in `androidApp/src/test/resources/turn/` are synthetic tones, not recorded voices. LEGION's `tools/turn/make_turn_golden.py` wrote them at LEGION commit `d5d0cd88624362a5f477b20ce9f568bd6b8531d3`. The `turn_one` scores in `golden.json` came later, from running turn-1-mini on the same tones with the Python example in its readme.

## three.js

The app bundles one script, `androidApp/src/main/assets/car3d/three.js`, which draws the 3D cars. The iPhone app bundles the same folder.

| File | Bytes | SHA-256 | Source | License |
| --- | --- | --- | --- | --- |
| `three.js` | 586,650 | `ce0e8e632ebe47e46d8baed26f4819a00c59636333e6251cc6017343ccf2e54a` | three.js 0.170.0 and the decoder of meshoptimizer 0.18 that it ships, from npm | MIT, Copyright 2010-2024 three.js authors, and MIT, Copyright (c) 2016-2022 Arseny Kapoulkine |

- `tools/vendor/vendor_three.py` builds the file with esbuild. It keeps only the parts that the viewer uses, and it puts both license texts at the top of the file.

## Red Hat fonts

The app bundles seven font files of Red Hat Display, Red Hat Text, and Red Hat Mono, as font resources in `androidApp/src/main/res/font/`. The Switchboard design spec in `docs/design/switchboard.md` lists the weights. The website in `site/fonts/` carries four of them, cut down to Latin letters and saved as WOFF2, with the license text beside them in `OFL.txt`.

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
