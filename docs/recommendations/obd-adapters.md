# Recommendation: OBD adapters for Otto, and the in-call setup flow

Status: issue #137. Step 1, this research, is on `dev`. Step 2, the in-call setup flow in [what was built](#what-was-built), is in review in #141 and uses the proposed defaults below. Every `[KEVIN: ...]` marker is a choice that only Kevin makes.

This page builds on [the transport recommendation](obd-adapter-transport.md), which Kevin accepted on 2026-12-11. That page covers why BLE is the main transport, how the app copes with clones, and the bench test plan. This page does not repeat it. It answers three questions from #137:

- Which adapters can Otto tell a user to buy today?
- What should Otto avoid naming?
- How should the in-call setup flow work?

Web pages were read on 2026-12-13 unless a line says otherwise. Code facts are from `origin/dev` at `a4e40e7`, except in [what was built](#what-was-built), which describes step 2.

## Recommendation

- Name the OBDLink CX first. It is the only adapter checked here that works with Otto's code today, works on an iPhone over BLE, publishes its GATT layout, and draws under 2 mA asleep. Otto's design keeps the adapter plugged in, so the sleep current matters.
- Name the Veepeak OBDCheck BLE+ as the cheaper choice. It runs BLE on both phones and lists every OBD-II protocol, J1850 included. It draws up to 15 mA on standby, and Veepeak tells owners to unplug it if the car sits for more than a week.
- Do not name the Vgate iCar Pro BLE4.0 until a bench test passes. Its GATT layout is not in Otto's list of known layouts, so it depends on the fallback path.
- Do not name any classic-only adapter. Kevin ruled on 2026-12-15 on #336 that Otto supports and recommends Bluetooth LE adapters only, of any brand, on both phones. Classic Bluetooth is not supported, so the OBDLink MX+, the OBDLink LX, the BAFX 34t5, and classic clones do not connect on either phone.
- Do not name a generic "ELM327 v1.5" or "v2.1" mini adapter. Kevin ruled on 2026-12-13 on #137 that Otto mentions cheap ELM327 clones when he recommends adapters: they are not recommended, but they work, with limits. They are slower and less reliable, and they may miss some data. The note is `AdapterPicks.CLONES`, beside the picks. By the #336 ruling, a cheap one must say "Bluetooth 4.0" or "BLE", or "works with iPhone", on its listing, and one that pairs with a PIN like 1234 does not connect. Kevin ruled on 2026-12-16 on #341 that Otto's always-on brief carries no listing words, so a buying answer in a call names the two picks and calls the clones not recommended. The listing words, `AdapterPicks.LISTING_WORDS`, show in two places: `SetupStop.NoAdapterFound`, with the PIN rule, and one line on the no-adapter scan screen on both apps, "Buying a cheap one? Check the listing says Bluetooth 4.0 or works with iPhone." Any listing sentence in the brief cost freeze-frame detail and hedges in unrelated answers on #341's gate runs.
- `[KEVIN: which adapters Otto names. Proposed: OBDLink CX first, Veepeak OBDCheck BLE+ second, Vgate iCar Pro BLE4.0 only after a bench test.]`

## What the app supports today

The Android app connects over BLE only. Kevin ruled on 2026-12-15 on #336 that this is policy: there is no classic Bluetooth fallback.

| Fact | Where |
| --- | --- |
| The app builds one radio, `BleRadio`, and hands it to `CarWatch`. | `androidApp/src/main/kotlin/app/otto/OttoApplication.kt:85` |
| `BleRadio` finds adapters with the BLE scanner only. | `androidApp/src/main/kotlin/app/otto/ble/BleRadio.kt:37`, `:54` |
| `BluetoothGattPeer` opens GATT with `TRANSPORT_LE`. | `androidApp/src/main/kotlin/app/otto/ble/BluetoothGattPeer.kt` |
| Known GATT layouts: `FFE0` with `FFE1`, `FFF0` with `FFF1` and `FFF2`, and the Nordic UART service. | `shared/garage/src/commonMain/kotlin/app/otto/garage/SerialEnds.kt:28` to `:36` |
| With no known layout, the link uses the first notify characteristic and the first write characteristic. | `SerialEnds.kt:45` to `:47` |
| A write characteristic with the write property gets write with response: each chunk waits up to 5 s for its acknowledgement, and a missing or failed one closes the link. Any other write characteristic gets write without response, with a 10 ms pause after each chunk. | `shared/garage/src/commonMain/kotlin/app/otto/garage/GattLink.kt` |
| A notify setup that is acknowledged with an error, or not at all, is logged, and the link opens anyway. An adapter that then stays silent fails the ATZ check as `AdapterSilent`. | `GattLink.kt` |
| The name list (`OBD`, `ELM`, `VLINK`, `VGATE`, `VEEPEAK`, `ICAR`, `V020`) only ranks sightings. It filters nothing out. | `shared/garage/src/commonMain/kotlin/app/otto/garage/AdapterRadio.kt:25`, `Scanning.kt:150` to `:151` |
| `ByteLink` is a suspend `write` and a `Flow` of incoming bytes. It names no transport. | `shared/obd/src/commonMain/kotlin/app/otto/obd/ByteLink.kt:5` to `:9` |
| `AdapterRadio` is the only port to the radio. A classic radio would be a second implementation of it. | `AdapterRadio.kt:17` to `:23` |

A search of `androidApp/` and `shared/` for `RFCOMM`, `BluetoothSocket`, `createRfcomm`, `SPP`, and the SPP UUID `00001101` finds nothing.

There is no `iosApp/` folder on `dev`. No iPhone adapter link exists. [The iOS strategy](ios-strategy.md) names Kable as one way to build a BLE link for both phones.

Kevin dropped the classic Bluetooth fallback on 2026-12-15 on #336. An Android user who already owns an MX+, an LX, or a classic clone needs a BLE adapter to use Otto.

## Adapters checked

### Does it work with Otto?

| Adapter | Radio | Otto on Android today | iPhone later, over BLE | Other apps can use it |
| --- | --- | --- | --- | --- |
| OBDLink CX | BLE 5.1 | Yes, known layout | Yes | Yes. OBDLink lists third-party apps and publishes a developer note. |
| Veepeak OBDCheck BLE+ | BLE and classic, Bluetooth 5.0 | Likely. Layout not published. | Yes | Yes. Veepeak has no app of its own. |
| Veepeak OBDCheck BLE | BLE for iOS, classic for Android (retail listing) | Likely, if its BLE side answers on Android. Not checked. | Yes | Yes |
| Vgate iCar Pro BLE4.0 | Two names: `IOS-VLINK` and `ANDROID-VLINK` | Not known. Layout not in Otto's list. | Yes | Yes, "compatible with most apps" |
| OBDLink MX+ | Classic, Bluetooth 3.0 | No. Classic is not supported. | No. iOS pairs it in Settings, the MFi path (inferred). | Yes, "dozens of 3rd party apps" |
| OBDLink LX | Classic | No | No. "Only OBDLink MX+ and CX currently support iOS." | Android only |
| BAFX 34t5 | Classic (inferred from "Android only") | No | No | Android and Windows apps |
| BlueDriver | Its own design | No | No | No. A rival says it works with its own app only. Not confirmed with BlueDriver. |
| Carista adapter | Not checked | Not checked | Not checked | Not confirmed. The Carista app needs a subscription for its advanced features. |
| Generic mini "ELM327 v1.5" or "v2.1" | BLE or classic, often unlabeled | Some BLE units work. Not checked per unit. | BLE units only | Varies |

### Details

| Adapter | GATT layout | Chip | US price, read 2026-12-13 | Current draw | Protocols |
| --- | --- | --- | --- | --- | --- |
| OBDLink CX | Service `FFF0`. Notify `FFF1`. Write `FFF2`. Also `180A`, and `FEF5` for internal use. Max MTU 247. No queued writes. | STN, from LEGION code, not on the vendor page | $79.95, obdlink.com. Amazon about $79.95 in June 2026, secondary. | 55 mA running. Sleep under 1 mA (product page) or under 2 mA (developer note). | CAN, J1939, raw CAN, ISO 9141, ISO 14230. No J1850. |
| Veepeak OBDCheck BLE+ | Not published | Not stated. "Compatible with ELM327 v2.2" | $41.99 on sale, veepeak.com | 35 mA or less running. 15 mA or less standby. | J1850 PWM and VPW, ISO 9141-2, ISO 14230-4, ISO 15765-4 CAN. No MS-CAN, SW-CAN, or J1939. |
| Veepeak OBDCheck BLE | Not published | Not stated | $31.98 at Walmart, search snippet only | 45 mA max running. About 12 mA asleep, secondary. | Not checked |
| Vgate iCar Pro BLE4.0 | Reported as service `18F0` with notify `2AF0` and write `2AF1`, and also service `E7810A71-73AE-499D-8C15-FAA9AEF0C3F2` with `BEF8D6C9-9C21-4C9E-B632-BD58C1009F9F`. Secondary. Units may differ. | Labeled "elm327 V2.3". Cannot be a genuine Elm chip if new (inferred, see below). | $33.99 on sale, vgatemall.com | Sleeps 30 minutes after the engine stops. No figure on the vendor page. Under 30 mA standby on a retail listing, secondary. | All OBD-II protocols, J1850, J1939 |
| OBDLink MX+ | Classic, no GATT | STN | $139.95, obdlink.com | 62 mA running. 2 mA sleep. Auto sleep and wake. | All OBD-II, plus Ford MS-CAN and GM SW-CAN |

Where to buy in the US:

- The OBDLink CX sells on obdlink.com with free US shipping. Its Amazon listing is "OBDLink CX Bimmercode Bluetooth 5.1 BLE OBD2 Adapter for BMW/Mini". The adapter works on any OBD-II car. The listing name targets BMW coders.
- The Veepeak OBDCheck BLE+ sells on veepeak.com. The BLE sells at Walmart and Newegg.
- The Vgate iCar Pro sells on vgatemall.com, eBay, and Walmart.
- Amazon and Walmart pages did not load for this research. Amazon returned 503, and Walmart showed a bot check. Check each price on the live page before Otto quotes it.

Two facts change what Otto says during setup:

- The OBDLink CX bonds. Subscribing to `FFF1` or writing to `FFF2` makes the phone show a pairing prompt. Bonding is open only for the first 5 minutes after the adapter powers on. So Otto must tell a CX owner to tap **Pair** when the phone asks, and to replug the adapter if more than 5 minutes have passed.
- The Vgate iCar Pro shows two names. Its page tells Android users to pick `ANDROID-VLINK`, which other apps use over classic Bluetooth (inferred). Otto's BLE scan sees `IOS-VLINK` only (inferred). Otto must not tell an Android user to pair `ANDROID-VLINK` in system settings.

## Clones to avoid

Elm Electronics, the maker of the real ELM327, has wound down. Its site says it "no longer sell[s] our integrated circuits", with a 2023 copyright line. So an adapter made today cannot hold a new genuine ELM327 chip (inferred). Every "ELM327" sold now is a clone or a maker's own compatible firmware. That is why the brand matters more than the version number.

| Sign | What it means | Source |
| --- | --- | --- |
| `ATI` returns `v1.5` | Elm never made a v1.5. The adapter is a clone. | ELM327 datasheet, version history: "Elm Electronics never made a v1.5". Primary. |
| `ATI` returns `v2.1` on a very cheap mini adapter | Genuine v2.1 existed. A 2022 teardown of a $3 "v2.1" unit found one small non-PIC chip, many bugs, and support for fewer commands than ELM327 v1.0. | CNX Software, 2022. Secondary. |
| A "v2.1" fake renamed to "v1.5" | One forum report says the makers of bad v2.1 units changed the version string to v1.5 and kept the same behavior. | FORScan forum. Secondary. |
| A PIC18F25K80 inside | Some PIC-based "v1.5" clones support the full v1.0 command set. A PIC inside is not proof of a good clone. One Wi-Fi unit with a PIC18F25K80 still failed as a bad clone. | Transparent Car blog, FORScan forum. Secondary. Genuine v2.x used the PIC18F25K80 (secondary). |
| Commands that return `?` | The adapter lacks them. A clone mimics the ELM327 in software, not in hardware. | ELM327 datasheet, page 78. Primary. |

Otto already copes with clones by probing each command and storing an adapter profile. See [how the app copes with clones](obd-adapter-transport.md#how-the-app-copes-with-clones). No complete, checked list of which commands each fake lacks was found.

## Shutdown, recall, and lock-in news

Searches on 2026-12-13 found no shutdown, recall, or end-of-life notice for OBDLink, Veepeak, or Vgate. The NHTSA recall database was not searched for adapters.

| Maker | What was found | Lock-in |
| --- | --- | --- |
| OBD Solutions (OBDLink) | A private company in Phoenix, Arizona, founded in 2002. A 3-year warranty. No 2026 news found. | The OBDLink app works only with OBDLink adapters. The CX itself is open: OBDLink publishes its UUIDs for app developers and lists third-party apps. |
| Veepeak | No recall or shutdown found. The Mini WiFi model is discontinued (OBD Advisor, secondary). | None. Veepeak has no app and lists third-party apps. |
| Vgate | No notice found. The iCar Pro 2S, with Bluetooth 5.3, is sold as the newer model. The maker's legal name was not confirmed. | None found |
| Elm Electronics | Wound down. Sells no more chips. | Not applicable |
| Carista | The Carista app sells Pro features for $49.99 a year, $19.99 for 3 months, or $9.99 a month (App Store listing). One review says an app update dropped support for an adapter. | The adapter's use outside the Carista app was not confirmed. Do not recommend it. |
| BlueDriver | Its App Store listing needs iOS 16. OBDLink says BlueDriver works with one app only. | Closed, per a rival's claim. Do not recommend it. |

## Other regions

This is a coverage note. The launch regions are not decided, and Kevin's region is not assumed here.

- Singapore. No OBDLink CX listing was found on Lazada or Shopee. Carousell has CX listings without visible prices, and one reseller sells an "export set" with no warranty. Newegg Singapore lists the MX+ at S$193.98. Import resellers list the Veepeak OBDCheck BLE at S$86 to S$109 and the BLE+ at S$103 to S$111. These prices come from search snippets, not from pages read directly. Each is roughly twice the US price.
- United Kingdom. Desertcart UK lists the Veepeak OBDCheck BLE at £44.59 and the BLE+ at £45.86. An eBay.de listing shows the BLE+ at £43.99.
- Australia. MyDeal lists the Veepeak OBDCheck BLE at A$127.95.
- Car coverage. Veepeak's manual lists OBD-II support for cars from 1996 in the USA, 1998 in Canada, 2001 petrol and 2004 diesel in the EU and UK, and 2006 petrol and 2007 diesel in Australia. It gives no year for Singapore. Not checked: when Singapore required OBD on new cars.
- The OBDLink store ships free in the US. Its shipping terms for other countries were not checked.

`[KEVIN: the launch regions, and whether Otto quotes prices outside the US. Proposed: Otto quotes US prices only, and elsewhere says where to look without a number.]`

## The in-call setup flow

The flow follows #137: Otto notices that no adapter has connected, explains what one is, says what to buy, helps find the port, guides the plug-in, and confirms the first read. It runs inside the normal call with no new setup screen, as [the product brief](../product-brief.md) requires.

### How Otto knows that no adapter has ever connected

- Use `Garage.adapters`. It is a map from adapter address to `AdapterProfile` (`shared/garage/.../Garage.kt:33`). `Scanning` adds an entry each time an adapter answers (`Scanning.kt:90`, `:94`, `:117`, `:130`), through `rememberAdapter` (`Garage.kt:50`). An empty map means that no adapter has ever answered on this install.
- The garage backs up and restores with Android backup (decided 2026-12-12). So a user on a new phone keeps the history, and Otto does not tell them to buy an adapter they own.
- Do not use `SavedHold`. It stores only the adapter held now (`SavedHold.kt:13` to `:26`). It is empty after the user forgets the adapter, so it cannot tell "never" from "not now".
- #126 added car details to the snapshot (`CarSetup`) and changed `CarTools.car` from a `StateFlow` to a function. It added no adapter state.
- An empty map does not mean the user owns no adapter. They may own one that never connected, such as a classic-only unit. Otto asks "Do you have one?" before it suggests a purchase.

### What was built

`shared/voice` imports only `shared/model`, and it reaches the car through ports it owns. Car data stays in context, so no turn waits on a fetch. No garage or vendor type crosses a port.

| Piece | Where | What it does |
| --- | --- | --- |
| `AdapterSeen` | `shared/voice` | `Unknown`, `Never`, `Before`, or `ConnectedNow` with the adapter's name, if it has one. `CarTools.adapter()` gives it, and each `ModelRequest` carries it. `OttoBrief.facts` turns it into one line, such as "OBD adapter: none has ever connected to this phone." |
| `adapterSeen` | `shared/cartools/.../AdapterSeens.kt` | Builds `AdapterSeen` from `Garage.adapters`, `CarWatch.state`, and the car that the adapter is in. A connected link wins. A garage that has not loaded is `Unknown`, and Otto does not offer the guide. Otherwise an empty map means `Never`. |
| `GuidedConnect` | `shared/garage`, as `CarWatch.guided` | Runs the same `Scanning` search and read as the scan screen, through the one link `AdapterLink` holds. It uses the held adapter when there is one, so it never opens a second link. Otherwise it reads the first nearby device named like an adapter as soon as it is seen, and does not pick other devices. A first read counts only when the stored codes were read. A scan from a car the garage does not know ends as `NeedsName`, and the guide returns that step at once, without a search, while the new car sheet is open. `Scanning` runs one read at a time and never reads over a pending new car scan. It runs one search at a time: a new search from the screen or the guide, a read, or a dismissed panel cuts the old search short, a search cannot start during a read, and only the running search writes the scan state. A guided search that the app cuts short ends as the stop `SearchReplaced`, `PickedInTheApp`, or `SearchDismissed`. An attempt that outlasts the caller's wait keeps running, and the next call gets its result, unless that result is more than a minute old. A failed attempt is thrown once, and the next call starts afresh. |
| `AdapterSetup`, `connect_adapter` | `shared/voice` port, `shared/cartools/.../GarageAdapterSetup.kt` | Returns `SetupResult`: `Connected` with the first read's codes, `NeedsName` with the codes or null when they were not read, `StillTrying` with the stage, or `Stopped` with a `SetupStop`. Each `SetupStop` holds the next step Otto gives. The app waits up to 8 s, inside the 10 s tool limit, and maps each `ScanProblem` to a stop. A read without the stored codes is the stop `CodesNotRead`. After `CarSilent`, `NewStandard`, or `CodesNotRead` the link stays open, so the tool says the adapter is connected but the first read did not work. |
| `PortLocations`, `find_obd_port` | `shared/voice` port, `shared/cartools/.../GaragePortLocations.kt` | Reads the make, model, and year from `CarSetup`. Answers with a checked location, "no OBD-II port" with the plug the car has instead, or "not in the table". Without the make, model, or year, it tells Otto to ask for them. The table is `checkedPorts` in `shared/garage/.../CheckedPorts.kt`. It covers the test cars by generation, and each entry links the web page that shows its spot. |
| `AdapterPicks` | `shared/voice` | The adapters Otto names, each with its price in whole US dollars, its Amazon listing, and one fact. It holds the proposed defaults: the OBDLink CX at about $80 and the Veepeak OBDCheck BLE+ at about $40. The Vgate iCar Pro is left out until a bench test passes. `OttoBrief` reads this table, so a change to the picks touches one file. |
| The guide in `OttoBrief` | `shared/voice` | Otto offers once to guide when no adapter has ever connected, and asks first whether the user owns one. It names only the picks, says why, says "about" for each price, and gives no price outside the US. It does not praise a brand, compare features unasked, push a purchase, read a link aloud, or offer a deal. Each pick it names shows as a card with its Amazon listing. It guides in short spoken steps, only while the car is parked, and stays quiet about the guide when an adapter is connected. |

`[KEVIN: should the picks come from the backend instead, so a price or pick changes without an app release?]`

Not done yet:

- The port table has no entries. `[KEVIN: the list of test cars for the curated table.]` Add each entry with the place it was checked.
- The Bluetooth permission prompt that `connect_adapter` raises on the call screen was tested only in Robolectric, not on a phone. A first prompt that the user closes without choosing may look like a refusal that Android will not ask about again, because `shouldShowRequestPermissionRationale` stays false. The call screen then offers the app settings for the rest of that call. Each new call prompts once again, so the user is never stuck. A prompt that returns no answer at all, as when another permission request cuts it off, is not read as a refusal. This is inferred from the Android docs, not seen.
- A first read from a car the garage does not know waits on the app's new car sheet. Otto says the read is not saved yet and asks the user to answer the sheet once parked. If that scan could not read the codes, Otto says so and calls `connect_adapter` again after the car is named. It never says the first read failed while the sheet is open.
- Nothing here was tried on a phone in a car.

### Where the port location comes from

| Source | Coverage | Rights | Verdict |
| --- | --- | --- | --- |
| EPA "OBD Diagnostic Link Connector (DLC) Charts" | Model years 1996 to 2000, US models. Built from maker answers under Clean Air Act section 208. EPA says some entries are best estimates. | A US government work, so likely public domain (inferred, not checked). | Too old for most users. Use it for the older test cars. |
| CarMD OBD Port API | US vehicles since 1996, by VIN or by year, make, and model, with images. | Commercial. Price not checked. | `[KEVIN: worth a price quote?]` |
| Consumer guides such as OBD Advisor, AutoPi, and Klavkarr | Partial. OBD Advisor claims 100 or more checked vehicles. | No license found. Do not scrape. | Not usable |
| OBDb on GitHub | Parameters and codes, not port locations | CC BY-SA | Not usable for this |
| The model's general knowledge | Broad, often right for common cars, never checked | No issue | Use it with a hedge: "On most Civics of that age it's under the dash, left of the steering column." |
| A curated table for the test cars | Only the test cars | Ours | Build first. Check each entry in the real car. |
| The knowledge base from #111 | Planned per make, model, year, and engine | Per source, still open in #111 | Add the port location as one structured field when #111 lands. Then retire the curated table into it. |

Recommendation: start with the curated table for the test cars, plus the model's knowledge with a hedge, plus the fallback. Move the table into the #111 knowledge base when it exists. No open, current dataset of port locations by make, model, and year was found.

`[KEVIN: the list of test cars for the curated table.]`

### The honest fallback

When neither the table nor the model is sure, Otto says so and describes the usual spot. Not confirmed: a 1998 EPA letter to makers may put the connector in the passenger compartment, between the driver's end of the dashboard and 300 mm past the car's centerline, with the preferred spot between the steering column and the centerline. That claim comes from a search snippet. The letter itself was not opened. See [Not confirmed](#not-confirmed).

Otto's words, as a draft:

> "I don't know the exact spot on your car. On most cars it's under the dashboard on the driver's side, within reach of the steering column. Look for a plug shaped like a flat trapezoid, about two fingers wide, with two rows of pins. Sometimes it sits behind a small cover marked OBD or DLC. A flashlight helps."

The connector shape comes from the SAE J1962 standard. SAE J1962 was not read for this page, so the shape is from general knowledge.

### The guided steps

1. Otto checks the adapter type first. If the user owns a classic-only adapter, such as one that pairs with a PIN like 1234, Otto says, in the first person, that it does not work with him, and that a cheap one works if the listing says Bluetooth 4.0 or works with iPhone. This holds on both phones.
2. The user plugs the adapter in. Otto asks them to turn the ignition on with the engine off. On a push-button car, the user presses the start button without the brake pedal (OBDLink MX+ quick start guide).
3. Otto runs `connect_adapter`. A BLE adapter needs no pairing in system settings. Veepeak tells iPhone users not to pair in Settings, and Vgate says the same for iOS. If the phone asks to pair, as the OBDLink CX makes it do, Otto tells the user to tap **Pair**.
4. Android asks for the Nearby devices permission on Android 12 and later. On Android 11 and earlier, location must be on (`BleRadio.kt:32`). Without the permission, `connect_adapter` stops with `PermissionMissing` and the call screen shows Android's prompt. Otto says "Tap Allow on your screen." Once the user allows it, the app connects by itself and Otto gives the result, with no need for the user to say they did. If the user refused before and Android will not ask again, the call screen shows an App settings button instead, the stop is `PermissionInAndroidSettings`, and Otto says the setting is in the app settings. When the user comes back with it allowed, the app connects by itself. The app waits for Otto's last words to finish playing and never cuts the user off. If the user's turn hears nothing, or the call is on hold, the app connects once the call is quiet again. If the user is talking, or speaks first, their turn connects once before Otto answers. If the user refuses, the next turn does not connect, so the prompt does not come back until Otto runs `connect_adapter` again.
5. The tool answers with the first read from the existing scan. Otto says what it found: "You're connected. Your car has no trouble codes stored", or each code. If the search or the read is still running after 8 s, the tool says so, and Otto tells the user and calls it again.
6. On a `SetupStop`, Otto gives the next step that `SetupStop.kt` holds for it. For example:
	- `NoAdapterFound`: check that the adapter is lit, that the ignition is on, and that the adapter is BLE. A PIN-paired adapter does not work, and a cheap one works if the listing says Bluetooth 4.0 or works with iPhone.
	- `CarSilent`: turn the ignition on.
	- `BluetoothOff` or `LocationOff`: fix the phone setting.
	- `PermissionMissing`: tap Allow on the call screen. `PermissionInAndroidSettings` or `PermissionInIphoneSettings`: allow it in the app settings.
	- `CouldNotConnect`: replug the adapter, then try within a few minutes, and tap **Pair** if the phone asks.

Without an adapter, Otto still diagnoses from what the user describes, and mentions what it cannot read only when the user asks for that (#137).

### What Otto says about cost and where to buy

Otto names two adapters, one price each, and where to buy them, in at most three short sentences. Then it stops. Kevin ruled on 2026-12-20 that the picks show as cards with their Amazon listings. Otto does not praise a brand, compare features unasked, or push a purchase. It uses no technical terms such as BLE, GATT, firmware, or bench test, other than an adapter's own name. A road test in #137 heard Otto take four sentences and say "pending a bench test", so the guide now carries this limit.

> "Two that work with me on Android and iPhone are the OBDLink CX, about 80 dollars, and the Veepeak OBDCheck BLE Plus, about 40, both on Amazon. I've put them on your screen. Cheap ELM327 clones work too, but they're slower and can miss data, so I don't recommend them."

- When Otto's words name a pick's brand, "OBDLink" or "Veepeak", the call shows an adapter card for that pick on Android and the iPhone. Case, spaces, and hyphens do not matter, so "OBD Link" counts. Words that say "connected", or that say "your" before the brand, show no card, so "your OBDLink CX is plugged in" shows none. The first version also needed a buying word such as "dollars", and a test on 2026-12-20 showed no card for "80 bucks". The card shows the name, the price, the pick's note, and a **View on Amazon** button that opens its listing. `AdapterTalk` reads the words, so the card costs no tool call and no extra model round. An adapter card is not about one car, so it stays when the call moves to another car.
- Each pick's listing is a plain Amazon product link with no affiliate tag. `AdapterPicks.kt` holds it with the pick, beside the price in whole US dollars. Otto's spoken price and the card's price both come from that number.
- Otto may say that it put the picks on the screen. It never reads a link aloud and never offers a deal.

- Otto gives how the two differ only when the user asks. The CX can stay plugged in for weeks, and the Veepeak is better unplugged if the car sits for a week. Each note lives once, in `AdapterPicks.kt`, and stays out of the default line.
- Otto mentions the cheap clones once, as not recommended but working, with limits. A buying answer in a call leaves out the listing words. The setup step and the scan screen carry them (#341).

- Otto says "about", because prices drift. The picks table holds the date each price was read.
- Otto says why it names these two: they work with him on both phones. He says it in the first person, such as "these work with me", by Kevin's rulings of 2026-12-13 on #151 and on #137. That is a fact about Otto, not an advert.
- `[KEVIN: affiliate links, yes or no. Proposed: no, as #137 proposes. An affiliate link needs a disclosure under the FTC endorsement rules (general knowledge, not checked) and changes how the line sounds.]` The card's links carry no affiliate tag until Kevin rules.
- Otto names no adapter for Ford MS-CAN or GM SW-CAN. Only the MX+ covers those, and it is classic Bluetooth, which Otto does not support (#336).

## Not confirmed

- The GATT layouts of the Veepeak BLE+, the Veepeak BLE, and generic BLE clones. No primary source publishes them.
- The Vgate iCar Pro BLE4.0 layout. Both reported layouts come from user posts, and units may differ. Whether Otto's fallback picks the right pair on this adapter is not known.
- Whether the OBDLink MX+ uses MFi on an iPhone. The quick start guide pairs it in iOS Settings under "Other Devices", which fits MFi. OBDLink does not say.
- Live Amazon and Walmart prices. Both pages blocked the fetch.
- Singapore prices, which come from search snippets.
- The sleep current of the Vgate iCar Pro BLE4.0 and the Veepeak OBDCheck BLE.
- The chip inside the Veepeak and Vgate adapters.
- Whether BlueDriver or the Carista adapter work with third-party apps.
- The 1998 EPA letter VPCD-98-14 on where the connector goes. Its content comes from a search snippet, and the letter was not opened. Otto's fallback words do not depend on it.

Before Otto names any adapter, run the bench test in [the transport recommendation](obd-adapter-transport.md#risks-and-what-to-test-first) on each adapter Otto names. Record the GATT layout and the sleep current.

`[KEVIN: approve buying the bench test adapters: an OBDLink CX, a Veepeak OBDCheck BLE+, and a Vgate iCar Pro BLE4.0, about $156 at the makers' prices.]`

## Sources

All read 2026-12-13 unless marked.

Primary:

- OBDLink CX product page: https://www.obdlink.com/products/obdlink-cx/
- OBDLink CX adapter notes, UUIDs, MTU, bonding, and sleep: https://support.obdlink.com/support/solutions/articles/43000746707-obdlink-cx-adapter-notes
- OBDLink MX+ product page: https://www.obdlink.com/products/obdlink-mxp/
- OBDLink MX+ iOS quick start guide: https://www.scantool.net/scantool/downloads/263/mxp_qsg_ios.pdf
- OBDLink compatible apps: https://www.obdlink.com/compatible-apps
- OBDLink app, App Store: https://apps.apple.com/us/app/obdlink/id879636351
- Veepeak OBDCheck BLE+ product page: https://www.veepeak.com/product/obdcheck-ble-plus/
- Veepeak OBDCheck BLE+ user instructions, V2.2509: https://cdn.shopify.com/s/files/1/0596/9123/7423/files/OBDCheck_BLE_Plus_User_Instructions-English.pdf
- Vgate store and iCar Pro BLE4.0 page: https://www.vgatemall.com/ and https://www.vgatemall.com/products-detail/i-9/
- Elm Electronics home page: https://www.elmelectronics.com/
- ELM327 datasheet, revision K: https://www.elmelectronics.com/wp-content/uploads/2017/01/ELM327DS.pdf
- EPA DLC charts, hosted by NC DEQ: https://deq.nc.gov/motor/inspect/dlc-locations/download
- EPA letter VPCD-98-14 on connector location, archived: https://webarchive.library.unt.edu/eot2008/20081106013114/http://www.epa.gov/otaq/cert/dearmfr/vpcd9814.pdf (seen in a search snippet, not opened)
- Carista OBD2, App Store: https://apps.apple.com/us/app/carista-obd2/id954363569
- BlueDriver, App Store: https://apps.apple.com/us/app/-/id445403397
- PR #126 file list: https://github.com/kevinmyo-code/carwiz/pull/126/files

Secondary:

- OBDLink, "MX+ vs BlueDriver", a rival's claim: https://www.obdlink.com/mxp/vs-bluedriver
- Vgate GATT layout reports: https://abrp.featurebase.app/p/add-odb-support-for-vgate-icar-pro-bluetooth-40-ble-2 and https://developer.cloud.tencent.com/ask/sof/1648550
- CNX Software, fake ELM327 adapters, 2022: https://www.cnx-software.com/2022/08/27/beware-of-fake-elm327-obd-ii-bluetooth-adapters/
- Transparent Car, counterfeit ARM ELM327, 2021: https://transparentcar.blogspot.com/2021/04/counterfeit-arm-elm327-is-worse-than.html
- FORScan forum, known problems with clones: https://forum.forscan.org/viewtopic.php?p=5601
- Wikipedia, ELM327: https://en.wikipedia.org/wiki/ELM327
- OBD Advisor, Veepeak BLE versus BLE+: https://obdadvisor.com/veepeak-ble-vs-ble-plus/
- ASINsight, OBDLink CX on Amazon, June 2026: https://www.asinsight.com/report/US/obdlink-cx
- CarMD OBD Port API: https://dev-website.carmd.com/?p=3683
- OBDb: https://github.com/OBDb
