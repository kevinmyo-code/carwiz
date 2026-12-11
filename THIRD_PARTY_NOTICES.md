# Third-party notices

## Generic trouble code list

- File: `shared/obd/dtc/sae-generic-codes.csv`.
- Source: the English titles in `data/generic/*.yaml` of obdex, github.com/foerbsnavi/OBDex, at commit `9ba1ffa095f3140d9e21b985b322ddea3134bb60`.
- License: CC0 1.0 Universal, a public domain dedication. It allows commercial use in a closed-source app and asks for no attribution. obdex's `LICENSE-DATA` is in [the license file](shared/obd/dtc/LICENSE-obdex-data.txt). obdex's MIT license covers only its tools, and carwiz uses none of them.
- Changes: carwiz keeps the code and the English title of each of the 9,533 generic codes and drops the other fields. `tools/vendor/vendor_obdex_codes.py` writes the file from an obdex clone.
- Coverage: the SAE-controlled code ranges P0, P2, P34, B0, C0, U0, and U3. Manufacturer-controlled codes are not in the list.

obdex says that SAE J2012 itself is copyrighted and that obdex text is written independently. Many obdex titles still match the SAE J2012 titles word for word. Nobody has checked whether SAE can claim rights in these short titles.

The list replaces the MIT-licensed list from github.com/mytrile/obd-trouble-codes, which had many titles shifted by one row. See [the LEGION reuse notes](docs/legion-reuse.md).
