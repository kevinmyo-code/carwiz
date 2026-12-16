# Proposal: Otto for power users, beyond consumer OBD2

Status: proposal. Kevin has not approved it. Nothing on this page is decided, planned, or ticketed. It asks whether Otto should serve people who tune and log their cars, and it proposes the cheapest way to find out.

Every source was read on 2026-12-12. Each claim carries a number that points to [Sources](#sources), or one of these labels.

- **opened**: the page or file was read for this proposal.
- **search**: a search result summarised the page, and the page itself was not opened.
- **API**: the fact came from GitHub's repository API, such as a licence.
- **inferred**: a conclusion drawn here.
- **general knowledge**: stated from memory, and not checked for this proposal.

A protocol or format is called **documented** only when its maker's own specification was opened or, where marked, found by a search. It is called **reverse engineered** when only third-party parsers exist.

## Summary

- Otto can reach an enthusiast's data in three ways: a log file that the user already has, a CAN broadcast from a standalone ECU, or the ECU's own tuning link. Cost and risk rise in that order.
- Importing a log file is the cheapest first step. It needs no hardware, no protocol, and no rule for a moving car. COBB writes CSV natively, and HP Tuners, Link, MoTeC, and Hondata through TuneLogs export it (search). EcuTek is not confirmed. The MegaSquirt family writes `.msl` text and `.mlg` binary logs, and EFI Analytics publishes the `.mlg` format [4].
- The MegaSquirt family is the most open. Its serial protocol, its CAN broadcast, and its log format are published by their makers [1], [2], [4]. Speeduino is open source under GPL-2.0, and rusEFI calls itself GPL (API).
- Haltech, Link, ECUMaster, and AEM publish their CAN dash streams, but not their tuning links (opened for Haltech, search for the rest). MoTeC does not publish its `.ld` log format (search) [9].
- The flash tuners are closed, and Hondata, COBB, and EcuTek now share one owner [24]. Otto should read the logs they export and never write to an ECU. The proposed rule is that Otto is read-only everywhere.
- AI review of a datalog already exists for HP Tuners logs, as three small web tools priced from free to $74.99 (search) [21]. None has voice. No tool of this kind was found for MegaSquirt, Speeduino, or rusEFI.
- The work needs one new module at first, `shared/datalog`, and later a `CanLink` port beside `ByteLink`.
- Kevin must decide whether power users are in the plan at all, whether Otto is read-only for good, and what Otto may say about a tune.

## Standalone and aftermarket ECUs

"iPhone" says whether an iPhone can reach the path without a vendor programme. Classic Bluetooth serial is Android only, as [the transport recommendation](../recommendations/obd-adapter-transport.md) found, and Otto does not support it on either phone (#336). The legal and warranty risk is the same for every row of this table, and [Legal and warranty risk](#legal-and-warranty-risk) gives it.

| ECU family | Data paths | Open, documented, licensed, or reverse engineered | What a phone needs | iPhone | What Otto could offer |
| --- | --- | --- | --- | --- | --- |
| MegaSquirt (MS2, MS3, MicroSquirt), tuned with TunerStudio | A serial tuning link. An 11-bit CAN dash broadcast. A 29-bit CAN protocol [3]. Logs as `.msl` and `.mlg`. | Documented. James Murray's serial protocol paper says it is "provided for interopability with Megasquirt" and may not be used with other engine management systems (opened) [1]. The CAN broadcast format is published (opened) [2]. TunerStudio is licensed software with a free Lite edition (opened) [5]. | A serial bridge on the ECU: classic Bluetooth, BLE, USB, or TCP. For the CAN broadcast, a CAN bridge. | BLE or TCP only. | Log talk-through first. Later, live values over the serial link. |
| Speeduino | The TunerStudio serial link. A secondary serial port that returns live data for one-letter commands (search) [6]. | Open source, GPL-2.0 (API). The protocol is described in its wiki (search) [6]. | A Bluetooth serial module such as an HC-05 at 115,200 bps (search), or USB. | BLE module only. Not checked. | The same as MegaSquirt. The cheapest ECU for a bench test. |
| rusEFI | The TunerStudio link over USB, Bluetooth serial, or CAN. A CAN gauge broadcast with a published DBC file. `.mlg` logs on an SD card (search) [7]. | Open source. The repository calls itself GPL (API). Its packet format is its own, not MegaSquirt's (search) [7]. | Bluetooth serial, which its wiki calls slow, or its CAN to Wi-Fi adapter (search) [7]. | Wi-Fi only. Not checked. | The same as MegaSquirt. |
| Link (G4+, G4X), tuned with PCLink | A USB tuning link. A "Generic Dash" CAN stream. Custom CAN streams. Logs in PCLink's own format, with CSV export (search) [8]. | The Generic Dash layout is in the PCLink help file (search, help file not opened) [8]. No specification for the tuning link or the native log format was found (inferred: they are not published). | A CAN bridge wired to the ECU's CAN bus. | Yes, with a BLE or Wi-Fi bridge. | Log talk-through from a CSV export. Later, live values from the dash stream. |
| MoTeC (M1, dash loggers), analysed with i2 | CAN, set up by the user (general knowledge). Logs as `.ld` files. i2 exports CSV (search) [9]. | Not published. A MoTeC forum moderator wrote in 2009 that the format is not released and that writing `.ld` files for i2 breaks the i2 licence (search) [9]. Parsers are reverse engineered, and the best known is GPL-3.0 (API) [9]. | Nothing for a log file. A CAN bridge for live data. | Yes for files. | Log talk-through from a CSV export only. |
| Haltech (Elite, Nexus), tuned with NSP | A published CAN broadcast protocol at 1 Mbit/s with 11-bit ids. Wi-Fi from Nexus units to NSP (opened for the protocol page, search for the rest) [10]. | The broadcast is documented by Haltech. No specification for the tuning link was found. | A CAN bridge. | Yes, with a bridge. | Live values from the broadcast. Log talk-through from CSV, if NSP exports it. Not checked. |
| ECUMaster (EMU Black, EMU Pro) | A CAN stream. ECUMaster sells a CAN Bluetooth adapter for its own Android dash app (search) [11]. | The CAN setup is in ECUMaster's manuals (search, not opened). | ECUMaster's adapter or a CAN bridge. | Not checked. | Live values. Log talk-through from a CSV export. |
| AEM (Infinity) | The AEMnet CAN stream, on by default and not user-configurable (search) [12]. Logs in AEMdata. | AEM publishes an AEMnet document (search, not opened) [12]. The log format was not found. | A CAN bridge. | Yes, with a bridge. | Live values. |

## Flash tuners and loggers

| Tool | Data paths | Open or closed | What a phone needs | Legal and warranty risk | What Otto could offer |
| --- | --- | --- | --- | --- | --- |
| HP Tuners (VCM Suite, MPVI4) | Logs as `.hpl`, with CSV export from VCM Scanner. The MPVI4 has Bluetooth to HP Tuners' own app for logging and gauges (search) [13]. | Closed. No third-party link to the interface was found. | Nothing for a CSV file. | High for flashing. None found for reading an exported log. | Log talk-through. This group already has AI tools [21]. |
| COBB Accessport | The handheld writes `datalog1.csv`, `datalog2.csv`, and so on. The user copies them off with Accessport Manager (search) [14]. | Closed device, plain CSV logs. | Nothing for the file. | COBB paid a $2.9 million civil penalty in 2024 over tunes that the EPA called defeat devices (search) [14]. | Log talk-through. |
| EcuTek (ProECU, ECU Connect) | A Bluetooth interface to EcuTek's own phone app, which shares a log by email or cloud drive (search) [15]. | Closed. | Nothing for a shared file. | As for any flash tune. | Log talk-through, if the shared file is CSV. Not confirmed. |
| Hondata (FlashPro, KPro, S300) | Bluetooth to Hondata's app, on iOS and Android. Hondata's page says that "Hondata Mobile supports the Elm 327 protocol, a text based datalogging protocol", and it lists Torque and the OBDLink app among the Android apps it tested (opened) [16]. TuneLogs, a third-party app, exports CSV (search) [16]. | Closed, with an ELM327-style side door. | Possibly the adapter link Otto already has (inferred, not tested). | As for any flash tune. | Log talk-through. Maybe live values through `shared/obd`. |

## CAN bus and manufacturer data

- **DBC files.** A DBC file names the signals inside CAN frames. The format is Vector's (general knowledge), and open parsers exist, such as `cantools` under MIT (API). `opendbc` holds reverse engineered DBC files for production cars under MIT (API) [19]. A DBC for a production car is a third party's guess, not the carmaker's data.
- **Adapters.** The OBDLink MX+ shows raw frames in its monitor mode (search, forum) [20], over classic Bluetooth, which Otto does not support on either phone (#336). WiCAN is an open adapter with BLE and Wi-Fi at $42, or $89 for the Pro (search) [17]. Its firmware is GPL-3.0 (API). CANable is a USB adapter, so it needs Android's USB host mode, and its original firmware was last changed in 2023 (API) [18].
- **ISO-TP and UDS.** These are the transport and the diagnostic service layer for manufacturer data. The standards are ISO 15765-2 and ISO 14229, which ISO sells (not checked). LEGION has both as plain Kotlin in `IsoTp.kt` and `Uds.kt`, per [the LEGION reuse notes](../legion-reuse.md). What each carmaker puts behind them is not published. The community project OBDb documents parameters for many models under CC-BY-SA-4.0 (API) [19].
- **Standalone ECUs are off the OBD port.** A Haltech or a Link sends its stream on a CAN bus that the builder wired. The user must connect the bridge to that bus, often with a pigtail (inferred).

## Log file formats

| Format | Written by | Status | Proposal |
| --- | --- | --- | --- |
| CSV | COBB natively. HP Tuners, Link, MoTeC, and TuneLogs by export (search). | Open, but each tool names its columns and units its own way. | Import first. Keep a table that maps each tool's column names to Otto's channel names. |
| `.msl` | TunerStudio and MegaLogViewer (search). | Tab-separated text. No specification was found, and none is needed to read it (inferred). | Import with CSV in the first phase. |
| `.mlg` | TunerStudio, and rusEFI's SD card (search) [7]. | Documented. EFI Analytics publishes the MLVLG version 2 specification, last revised on 2022-08-08 (opened) [4]. | Write a parser from the specification in the second phase. |
| MoTeC `.ld` | MoTeC loggers. Some racing simulators also write it (general knowledge). | Reverse engineered only. The known parser is GPL-3.0, which Otto cannot copy into a closed app (inferred). | Defer. Ask the user to export CSV from i2. |
| HP Tuners `.hpl`, Link PCLink logs | VCM Scanner, PCLink. | No specification was found (inferred: not published). | Do not parse. Use the CSV export. |

## Who already serves these users

- **Dash apps.** RealDash supports MegaSquirt, ECUMaster, and others, and sells an optional yearly subscription (search) [23]. EFI Analytics has Shadow Dash for Android, and the older MSDroid may no longer be supported (search) [23].
- **Vendor apps.** HP Tuners, EcuTek, Hondata, and ECUMaster each have a phone app for their own hardware (search) [11], [13], [15], [16].
- **AI log review.** StreetTunedAI reads HP Tuners and EFILive logs for $74.99, which includes the first month. It describes a fixed analyser with an AI layer that explains the findings. TuneVault is $39. 723 by Travis is free (all search, from the vendors' own pages) [21].

No voice product for datalogs was found. The search was "AI datalog analysis tuning app upload log HP Tuners COBB MegaSquirt AI review datalog knock AFR 2026", run on 2026-12-12.

## What Otto could offer

- **Talk through a datalog.** The user imports a log and calls Otto. Otto says what the pull shows: where knock retard appeared, where the mixture went lean, how hot the intake air got.
- **Explain a term in context.** "What is knock retard, and is 3 degrees at 5,500 rpm bad on this engine?"
- **Prepare a note for the tuner.** Otto lists the events with their times and values, so the user sends the tuner facts.
- **Compare two logs.** Before and after a change.
- **Warn on a live value.** With a live link, Otto speaks when a value leaves its safe range. Kevin ruled on 2026-12-11 that Otto does this for OBD values (#53). The v1 requirements keep continuous logging, and talking while the car moves, out of v1.

Otto would not write a tune, flash an ECU, or change a setting.

## Legal and warranty risk

- **Reading is not tampering.** The Clean Air Act cases found here are about products that change or defeat emissions controls. COBB's 2024 settlement covered tunes, and the EPA alleged over 81,000 devices (search) [14]. Otto reading a log changes nothing on the car (inferred, not legal advice).
- **A standalone ECU replaces the factory engine computer.** On a road car that removes the factory emissions diagnostics, so these ECUs are sold mostly for off-road and competition use, and the car's powertrain warranty is already gone (general knowledge, not checked). Otto reading such an ECU's data adds no risk to that (inferred, not legal advice).
- **Enforcement moved in 2026, and the law did not.** The Justice Department said in January 2026 that it would stop criminal charges for OBD tampering. Civil penalties stay, at up to $5,911 for each vehicle or device. A presidential memorandum of 2026-06-29 and EPA guidance of 2026-07-01 changed little, by one law firm's reading (all search) [22].
- **Advice is the exposure.** If Otto tells a user how to delete an emissions control, Otto helps with tampering. The safety limits decision should cover this.
- **Licences on the sources.** The MegaSquirt serial paper limits its use to MegaSquirt systems [1]. Speeduino, rusEFI, the WiCAN firmware, and the MoTeC parser are GPL, so Otto can read their documents but cannot copy their code into a closed commercial app (inferred). A lawyer should confirm both points before Phase 3.
- **ECU definition files.** TunerStudio reads an `.ini` file that maps the serial bytes to channels for each firmware (general knowledge). Shipping those files inside Otto raises the same licence question. Letting the user pick the `.ini` from their own TunerStudio project avoids it (inferred).
- **Warranty.** A flash tune can cost the owner a powertrain warranty claim (general knowledge). Otto does not flash. Whether a CAN bridge on a production car's bus affects a warranty was not checked.

## How it fits Otto's architecture

The plan follows [the code structure rule](../../.claude/rules/code-structure.md). Each vendor sits behind a port that shared code owns, and a new shared module imports `shared/model` only.

| Piece | Where | Job | When |
| --- | --- | --- | --- |
| `shared/datalog` | New module. May import `shared/model`. | Parse a log into channels and samples. Find events with fixed rules. Build the digest that Otto reads. | Phase 1 |
| `LogFileSource` | Port in `shared/datalog`. | Hand over the name and bytes of a file that the user picked. The Android file picker is its adapter in `androidApp`. | Phase 1 |
| `LogFormat` | Interface in `shared/datalog`, with one implementation per format. | Turn bytes into a `Datalog`, or return an error value that names the line that failed. | Phase 1, then one per format |
| `CarTools` | Existing port in `shared/voice`. | Carry the digest to Otto, and answer one new tool that returns a short window of samples. The tool counts against the budget of about five. `shared/voice` still imports only `shared/model`. | Phase 1 |
| `ByteLink` | Existing port in `shared/obd`. | Carry the serial link to a MegaSquirt, Speeduino, or rusEFI ECU. It is a byte stream, which is what those links are. | Phase 3 |
| `CanLink` | New port, beside `ByteLink`. | Carry CAN frames in and out, with filters. Adapters: WiCAN over BLE or Wi-Fi, CANable over USB, and an ELM327 or STN adapter in monitor mode as a read-only fallback. | Phase 4 |
| DBC decoding, ISO-TP, and UDS | A new `shared/can` module, or `shared/obd`. | Turn frames into named values. | Phase 4 and 5 |

Three points need a ruling before the code that depends on them.

- **Where `ByteLink` lives.** A module for standalone ECUs cannot import `shared/obd` under today's table. Either `ByteLink` and `CanLink` move to a small `shared/link` module, or the new module is allowed to import `shared/obd`. Either way, the same pull request edits `SHARED_MAY_IMPORT` in `repo_check.py` and says why. This proposal changes no rule.
- **How a log reaches the model.** The fast-turn rules in [the architecture](../architecture.md) allow about five tools, keep the car's data in context, and let a tool call read only local data. A log of 100,000 rows cannot go in the prompt. `shared/datalog` reduces it on the phone to a digest: the channel list with units and ranges, each full-throttle pull as a short table at fixed rpm steps, and the events that the rules found. The digest is loaded before the call, like the car's codes. One tool returns a small window of rows from local data. A target of 1,500 tokens for the digest is a guess to measure in Phase 1. `shared/datalog` and `shared/voice` do not import each other. The `CarTools` adapter in `androidApp`, which is `GarageCarTools` today, maps the digest into what `shared/voice` carries.
- **Who judges a live value.** Code compares the value with its limit, and Otto only speaks the result. The model never watches a stream.

Names follow the rule: no `Manager`, `Helper`, `Util`, or `Session`.

## Phased plan

| Phase | What | Proves | Needs |
| --- | --- | --- | --- |
| 0. Ask | Collect 20 real logs in at least 4 formats, with their owners' consent. Keep them out of this repository. Interview 5 to 8 enthusiasts and 2 tuners. By hand, build a digest for 5 logs, give it to the text model, and have the owners rate the answers. | Whether anyone wants this, and whether the answers are good enough to trust. | No code. A few days. |
| 1. Import and talk | CSV and `.msl` import, the digest, and a call about the log. | That a log call works end to end on a phone. | `shared/datalog`, the file picker, one `CarTools` tool. |
| 2. More formats | The `.mlg` parser from the published specification. Column maps for HP Tuners, COBB, EcuTek, TuneLogs, Link, and MoTeC exports. | Coverage. | Sample files from Phase 0. |
| 3. Live, serial | Read-only live values from Speeduino first, then rusEFI and MegaSquirt, over `ByteLink`. Spoken warnings. | That Otto can watch a standalone ECU. | The `ByteLink` ruling, the licence check, a bench ECU, and the safety limits for a moving car. |
| 4. Live, CAN | `CanLink` with a WiCAN, and the published dash streams of Haltech, Link, ECUMaster, AEM, MegaSquirt, and rusEFI. | That one port serves every CAN ECU. | A CAN bridge and one ECU of each make to test. |
| 5. Manufacturer data | UDS reads on production cars. | Depth on stock cars. This is also recommendation 4 for v2 in [the market research](../recommendations/market-research.md). | The data sources decision. |

Deferred with no date: native MoTeC `.ld`, native `.hpl` and PCLink logs, USB adapters on iPhone, and MoTeC M1 links. Never, under the proposed rule: writing a tune, flashing, or changing an ECU setting.

Phase 0 is the cheapest step that proves demand. It costs no code and can run beside the v1 checkpoints. Each later phase starts only when the one before it gave a reason to go on.

## What Kevin must decide

1. Whether power users are part of Otto's plan, and whether Phase 0 may run during v1.
2. Whether Otto is read-only for good: no tune writes, no flashing.
3. What Otto may say about a tune. One option: Otto explains and flags what a log shows, tells the user to take a change to their tuner, and refuses help with emissions deletes.
4. Whether this is the same Otto in the same app, or a separate mode or paid tier. [The v1 requirements](../prd-v1.md) say that Otto is the only personality.
5. Whether to pay a lawyer to check the licence points before Phase 3.
6. Who the Phase 0 testers are, and whether Kevin has a car with a standalone ECU or a flash tune to test on.

The same questions are proposed as rows in [the open decisions](../open-decisions.md). They are proposals there too.

## News from the last 12 months

Searches on 2026-12-12 looked for shutdown, acquisition, and price-change news for HP Tuners, COBB, EcuTek, Hondata, Haltech, Link, MoTeC, ECUMaster, AEM, Holley, and EFI Analytics. A search that finds nothing does not prove that nothing happened.

- **Hondata has a new owner.** Engineered Performance Technologies bought Hondata in May 2026. The group already held COBB and EcuTek, so three of the four flash tuners on this page share an owner (opened) [24].
- **HP Tuners is moving toward phones and its own ECU.** Its 2026 announcements include connected datalogging named VCM Telemetry, an ECU named Core, and a display named Render (search, mostly HP Tuners' own articles) [25].
- **Haltech** has belonged to Race Winning Brands since 2022 (search) [26].
- No ownership or price news turned up for COBB, EcuTek, Link, MoTeC, ECUMaster, AEM, or EFI Analytics.

No news search ran for Speeduino, rusEFI, WiCAN, CANable, OBDLink, RealDash, or the three AI log tools. The Speeduino and rusEFI repositories both took commits in the two days before 2026-12-12 (API).

The searches were these.

- "2026 news HP Tuners OR COBB Tuning OR EcuTek OR Hondata acquisition OR shutdown OR price increase OR EPA settlement"
- "HP Tuners 2026 news acquisition OR acquired OR price increase OR credits price OR lawsuit"
- "2026 news Haltech OR Link ECU OR MoTeC OR ECUMaster OR AEM Electronics Holley OR EFI Analytics TunerStudio acquisition OR acquired OR discontinued OR price increase"
- "Haltech OR Link Engine Management OR MoTeC OR ECUMaster 2026 acquired OR acquisition OR new owner OR price increase announcement"

## What was not checked

- The contents of the Link, ECUMaster, and AEM CAN documents, and the MegaSquirt 29-bit CAN paper [3].
- Whether NSP, ECU Connect, and AEMdata export CSV.
- Any BLE serial bridge on a real standalone ECU. Whether Otto's BLE layouts fit one is a guess.
- Hondata's ELM327 mode on real hardware, the OBDLink MX+ monitor mode, and the STN command manual.
- Prices of the ECUs and of TunerStudio's paid editions.
- Reddit and tuner forums for demand. The search tool cannot reach Reddit.
- California's rules, which are stricter than the federal ones.
- The quality of the three AI log tools. Only their own pages were found.

## Sources

| No. | Page | Address | How read |
| --- | --- | --- | --- |
| 1 | Megasquirt serial protocol, 2014-10-28 | http://www.msextra.com/doc/pdf/Megasquirt_Serial_Protocol-2014-10-28.pdf | Opened |
| 2 | Megasquirt CAN realtime data broadcasting format, 2016-02-17 | http://www.msextra.com/doc/pdf/Megasquirt_CAN_Broadcast.pdf | Opened |
| 3 | Megasquirt 29-bit CAN protocol, 2015-01-20 | http://www.msextra.com/doc/pdf/Megasquirt_29bit_CAN_Protocol-2015-01-20.pdf | Found, not read |
| 4 | EFI Analytics, MLG binary log format 2.0 | https://www.efianalytics.com/TunerStudio/docs/MLG_Binary_LogFormat_2.0.pdf | Opened |
| 5 | TunerStudio product page | https://www.tunerstudio.com/index.php/tuner-studio | Opened |
| 6 | Speeduino repository and wiki | https://github.com/speeduino/speeduino and https://github.com/speeduino/wiki.js/blob/master/Bluetooth.md | API and search |
| 7 | rusEFI repository and wiki | https://github.com/rusefi/rusefi, https://wiki.rusefi.com/CAN, and https://wiki.rusefi.com/Bluetooth | API and search |
| 8 | Link ECU forum threads on the Generic Dash stream and on CSV export | https://forums.linkecu.com/topic/1873-generic-dash-can-stream-information/ and https://forums.linkecu.com/topic/17428-exporting-logs-to-megalogviewer-hd/ | Search |
| 9 | MoTeC i2 page, a MoTeC forum thread on the log format, and the `ldparser` repository | https://www.motec.com.au/i2/, https://forum.motec.com.au/viewtopic.php?p=2241, and https://github.com/gotzl/ldparser | Search and API |
| 10 | Haltech ECU broadcast CAN protocol and CAN protocol specification | https://support.haltech.com/portal/en/kb/articles/haltech-can-ecu-broadcast-protocol and https://support.haltech.com/portal/en/kb/articles/haltech-can-protocol-specification | Opened and search |
| 11 | ECUMaster Bluetooth CAN manual | https://www.ecumaster.com/files/Manuals/BT_CAN_Manual.pdf | Search |
| 12 | AEMnet public document | https://cdn.shopify.com/s/files/1/0036/0615/1235/files/AEMNet_170116_Public.pdf | Search |
| 13 | HP Tuners VCM Suite page and a tuner's logging guide | https://www.hptuners.com/vcm-suite/ and https://5startuning.com/datalog-hptuners/ | Search |
| 14 | COBB's datalog guide and the EPA's page on the COBB settlement | https://cobbtuning.atlassian.net/wiki/spaces/PRS/pages/571899907/How+To+Datalog and https://www.epa.gov/enforcement/cobb-tuning-products-llc-clean-air-act-settlement | Search |
| 15 | EcuTek's ECU Connect datalogging guide | https://ecutek.atlassian.net/wiki/spaces/SUPPORT/pages/327690/ECU+Connect+Datalogging | Search |
| 16 | Hondata Mobile and TuneLogs | https://hondata.com/mobile and https://play.google.com/store/apps/details?id=com.tunelogs | Opened for Hondata. Search for TuneLogs. |
| 17 | WiCAN product page and firmware | https://www.meatpi.com/products/wican-pro/ and https://github.com/meatpiHQ/wican-fw | Search and API |
| 18 | CANable firmware | https://github.com/normaldotcom/canable-fw | API |
| 19 | `opendbc`, `cantools`, and OBDb | https://github.com/commaai/opendbc, https://github.com/cantools/cantools, and https://github.com/OBDb | API |
| 20 | RaceChrono forum on the OBDLink MX+ monitor mode | https://racechrono.com/forum/discussion/comment/12743/ | Search |
| 21 | StreetTunedAI, TuneVault, and 723 by Travis | https://www.streettunedai.com/, https://gettunevault.com/, and https://www.723bytrav.com/ | Search |
| 22 | Arnold & Porter and Thompson Hine on tampering enforcement in 2026 | https://www.arnoldporter.com/en/perspectives/blogs/environmental-edge/2026/07/new-presidential-memorandum-and-epa-guidance-on-vehicle-tampering and https://www.thompsonhine.com/insights/mobility-matters-quarterly-march-2026/ | Search |
| 23 | RealDash on the App Store and DIYAutoTune on displays for MegaSquirt | https://apps.apple.com/us/app/id1088758424 and https://www.diyautotune.com/support/tech/other/displays-data/ | Search |
| 24 | Motor1 on the sale of Hondata | https://www.motor1.com/news/802188/hondata-honda-acura-engine-tuner-private-equity/ | Opened |
| 25 | HP Tuners articles, and Off Road Xtreme on the Render display | https://www.hptuners.com/articles/ and https://www.offroadxtreme.com/features/sema-coverage/forget-about-your-laptop-with-hp-tuners-render-display-for-custom-tuning/ | Search |
| 26 | Business Wire, 2022-05-11, on the sale of Haltech | https://www.businesswire.com/news/home/20220511006064/en | Search |
