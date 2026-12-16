# Recommendation: OBD adapter transport

Status: decided on 2026-12-11. Kevin accepted this recommendation. The decision is recorded in [the open decisions](../open-decisions.md). On 2026-12-15, on #336, Kevin dropped the classic Bluetooth fallback: Otto supports and recommends BLE adapters only, on both phones. The classic fallback and the MX+ advice below are superseded.

## Recommendation

- Make Bluetooth Low Energy (BLE) the primary transport on Android and on iPhone. Support any ELM327-compatible BLE adapter, including cheap clones.
- Keep classic Bluetooth (RFCOMM with the Serial Port Profile) as an Android-only fallback. LEGION already has a working classic transport, and the OBDLink MX+ and LX connect to Android over classic Bluetooth only.
- In the app, recommend the OBDLink CX ($79.95, BLE) because it works on both phones. Offer the OBDLink MX+ ($139.95) to Android users who need the Ford MS-CAN and GM SW-CAN networks.
- Leave Wi-Fi adapters and MFi (Apple's "Made for iPhone" program) out of v1. Before the iOS launch, ask OBD Solutions whether it will approve carwiz for the MX+ on iPhone.
- Put the ELM327 protocol code in a pure Kotlin module that depends only on a small byte-link interface. Each platform supplies its own byte links.

## Why

- An iPhone app cannot open a serial link to a classic Bluetooth ELM327 clone. Core Bluetooth covers BLE and, since iOS 13, GATT over classic Bluetooth. Apple's WWDC 2019 session on that feature mentions GATT only, not RFCOMM or the Serial Port Profile (inferred from the session, not stated by Apple). Classic clones do not run GATT.
- The External Accessory framework reaches classic Bluetooth accessories only when the accessory is in the MFi program. The developer agreement, section 3.3.7 A, also requires the accessory maker to add the app to its approved list and to get Apple's approval for that addition. So the MX+ on iPhone depends on OBD Solutions, not on carwiz code.
- BLE works on both platforms with no deal with a vendor. Kevin reports that cheap clones are mostly BLE now (not checked). Vgate still sells both a BT3.0 SKU ($28.99) and a BLE4.0 SKU ($33.99) of the iCar Pro, so classic clones are still on sale.
- Wi-Fi works on both platforms over TCP, but the phone must join the adapter's own network. The voice agent needs the internet in every turn. How each OS routes internet traffic while it is joined to a Wi-Fi network with no internet is not checked. iOS also asks for Local Network permission (`NSLocalNetworkUsageDescription`).
- LEGION already proves the shape. At commit `d5d0cd8`, `vehicle/ObdTransport.kt` has three byte links behind one interface: `RfcommTransport`, `BleTransport`, and `TcpTransport`. This corrects the open-decisions row, which says that LEGION uses classic Bluetooth only. LEGION's link is a JVM `InputStream` and `OutputStream` read by `Elm327Io` with a 20 ms polling loop. That design cannot run on iOS. Replace it with a suspend `write(bytes)` and a `Flow` of incoming bytes, which fits Core Bluetooth callbacks and Kotlin Multiplatform. The iOS strategy decision is still open. A pure Kotlin module with no `android.*` imports serves both candidates.

## Options compared

Prices are the vendor's own store prices in USD, read 2026-12-11.

| Option | Android | iPhone | Price | Command set | Verdict |
| --- | --- | --- | --- | --- | --- |
| Classic Bluetooth clone | Yes, RFCOMM | No | Vgate iCar Pro BT3.0 $28.99 | ELM327 clone. Optional commands vary. | Android fallback only |
| BLE clone, for example Vgate iCar Pro BLE4.0 | Yes, GATT | Yes, Core Bluetooth | $33.99 | ELM327 clone. Vgate specs not checked on a vendor page. | Supported in v1 |
| Veepeak OBDCheck BLE+ | BLE or classic | BLE | $41.99 | "Compatible with ELM327 v2.2". J1850 yes. No MS-CAN or SW-CAN. | Supported in v1 |
| OBDLink CX | BLE 5.1 | BLE 5.1 | $79.95 | STN chip, ELM327 plus ST commands (from LEGION code, not on the vendor page). The vendor list omits SAE J1850. | Recommended adapter |
| OBDLink MX+ | Classic, Bluetooth 3.0 | Through MFi only (inferred), after OBD Solutions approves carwiz | $139.95 | STN chip. Adds MS-CAN and SW-CAN. | Recommended on Android. iPhone later. |
| OBDLink LX | Classic | No, "not iOS compatible" | $89.95 | STN chip | Works through the Android fallback |
| vLinker MS | Classic or BLE | MFi by default, BLE mode on a switch | $74.99 | ELM327 compatible | Works in BLE mode |
| Wi-Fi clone, for example Vgate iCar Pro Wi-Fi | Yes, TCP | Yes, TCP | $32.99 | ELM327 clone | Not in v1. Keep TCP for the emulator in tests. |

LEGION's diagnostics use `AT` commands only: `ATH1`, `ATS1`, `ATCAF1`, `ATSH`, `ATCRA`, `ATCP`, the `ATFC*` flow-control commands, `ATST`, `ATAR`, `ATRV`, and `ATDPN`. LEGION sends `STI` once, to tell an STN chip from an ELM327. No ST command is required. So every adapter in the table runs LEGION's command set, unless a clone lacks an optional command.

## How the app copes with clones

The app probes each adapter at connect time and stores an adapter profile per device. The voice agent reads that profile, so it can say what this adapter cannot do.

- Fake version strings. Clones often report `v1.5` or `v2.1` whatever chip is inside. Do not trust `ATI`. Send `STI` to detect an STN chip. Probe each optional command once and record `OK` or `?`. LEGION's `ElmSetup` already treats a failed `ATFCSH` or `ATCP` as a capability flag.
- Missing commands. Turn off the feature that needs the missing command. Without `ATCP` or the `ATFC*` commands, the module scan is off and engine codes over the standard request still work.
- BLE service and characteristic UUIDs. Try known layouts in order: HM-10 `FFE0` with `FFE1`, Vgate style `FFF0` with `FFF1` and `FFF2`, and the Nordic UART service. Then fall back to the first notify characteristic and the first write characteristic. Log any unknown layout. LEGION's `BleTransport` does this today. Write in chunks no larger than the negotiated MTU.
- Slow or dropped replies. Send one command at a time. Drain stale bytes before each command. Read until the `>` prompt with a timeout for each command. Raise `ATST` when replies are slow. After repeated silent timeouts, reconnect the link. LEGION saw a link that stalled without an error, so build this in from the start.
- iPhone onboarding. A classic clone never shows up in the app on an iPhone. Before purchase, the app and its store page must tell iPhone users to buy a BLE adapter. A dual-mode adapter such as the Veepeak BLE+ uses BLE on an iPhone.

## Risks and what to test first

1. Reading codes is the core feature, and LEGION's `read_codes` failed in 4 of 4 calls. Prove a full code read over BLE on an OBDLink CX and on one cheap BLE clone first.
2. Buy an OBDLink CX, a Veepeak BLE+, a Vgate iCar Pro BLE4.0, one low-cost BLE clone, and one classic clone. For each one, record `ATI`, `STI`, the result of each optional command, the GATT layout, and the round-trip time of `0100` and `03`.
3. Measure BLE and classic Bluetooth throughput for live telemetry (not checked).
4. The OBDLink CX vendor list omits SAE J1850. Older Ford and GM cars may need another adapter (inferred). Check this on a 1996 to 2007 car.
5. Ask OBD Solutions what MX+ approval for iPhone needs, and how long it takes.
6. Telemetry logging in the background on iOS needs a check of Core Bluetooth background modes (not checked).

## Sources

All read 2026-12-11.

- Apple, External Accessory: https://developer.apple.com/documentation/externalaccessory
- Apple, Core Bluetooth: https://developer.apple.com/documentation/corebluetooth
- Apple, WWDC 2019 session 901, "What's New in Core Bluetooth": https://developer.apple.com/videos/play/wwdc19/901/
- Apple Developer Program License Agreement, section 3.3.7 A: https://developer.apple.com/support/terms/apple-developer-program-license-agreement/
- Apple, `NSLocalNetworkUsageDescription`: https://developer.apple.com/documentation/bundleresources/information-property-list/nslocalnetworkusagedescription
- Android, connect Bluetooth devices: https://developer.android.com/develop/connectivity/bluetooth/connect-bluetooth-devices
- Android, Bluetooth permissions: https://developer.android.com/develop/connectivity/bluetooth/bt-permissions
- OBDLink MX+, CX, and LX: https://www.obdlink.com/products/obdlink-mxp/, https://www.obdlink.com/products/obdlink-cx/, https://www.obdlink.com/products/obdlink-lx/
- Veepeak OBDCheck BLE+: https://www.veepeak.com/product/obdcheck-ble-plus/
- Vgate store prices: https://www.vgatemall.com/
- vLinker MS modes, Vgate forum: https://forum.vgatemall.com/showthread.php?tid=6657
- LEGION at commit `d5d0cd8`: `vehicle/ObdTransport.kt`, `vehicle/BleTransport.kt`, `vehicle/Elm327Io.kt`, and `vehicle/diag/ElmSetup.kt` in https://github.com/kevinmyo-code/legion
