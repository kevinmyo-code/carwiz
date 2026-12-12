# Market research: where Otto fits

Status: research for Kevin. Nothing on this page is decided. Product direction and price belong to Kevin, and every recommendation below is a proposal.

Every source was read on 2026-12-12. The laptop clock was checked against a server `Date` header first. Each claim carries one of these labels, or a number in brackets that points to [Sources](#sources).

- **Play** or **App Store**: the product's own store listing, opened for this page. [Store listings](#store-listings) gives each address.
- **search**: a search result summarised the page, and the page itself was not opened. Treat the figure as unconfirmed.
- **inferred**: a conclusion drawn here, not a fact from a source.

Otto has not shipped. This page compares the competitors with the scope that [the v1 requirements](../prd-v1.md) propose.

## Summary

- The idea of a phone call to an AI mechanic is already on sale. FIXD, which says it has sold over 3 million sensors [1], has an "AI Mechanic Hotline" with voice calls, transcripts, and photos. It was live by July 2026 (App Store). The 25 release notes read here start on 2026-06-26 and do not show its launch.
- FIXD also covers most of the rest of Otto's v1 list: a used car Buyer's Guide (September 2026), a logbook that reads receipt photos (December 2026), and a logbook PDF to share (Play, App Store).
- At least five small apps pair an AI assistant with a generic ELM327 adapter: OBDAI, Mike, MECH AI, CarSense, and MechanicAI. OBDAI and Mike have hands-free voice. The largest, MECH AI, has over 100,000 Play downloads and no voice in its listing. OBDAI has 82 Play reviews, and Mike has 1 App Store rating.
- The most common complaint in this market is billing, not features: trials that renew at $99.99 a year, credits for small jobs, and forced accounts (Play reviews, [5]).
- The gap that the evidence supports best is a voice mechanic that works with the adapter the user already owns, at a plain price. The pages of FIXD, BlueDriver, Carly, OBDeleven, Innova, and Autel each name only the vendor's own hardware.
- Several logbook apps are neglected. Fuelly's iPhone app was last updated in June 2024, Simply Auto's Android app in October 2024, and aCar is rated 2.0 after a forced login (Play, App Store). The strong one is CARFAX Car Care, which is free and has 129.7K App Store ratings.
- Carmaker and platform assistants now talk about the car without an adapter. Gemini answers from the owner's manual in cars with Google built-in [12]. ChatGPT runs in CarPlay but "cannot access maps, vehicle information, or live location" [11].
- The first proposal is a test, not a feature. Run FIXD's AI Mechanic Hotline and OBDAI next to Otto on the same car, and measure where Otto is better.

## Consumer OBD apps and adapters

Ratings are the store's average and its count of reviews or ratings. "Own hardware" means that the vendor's pages name only its own adapter. Complaints come from the reviews shown on the product's Play listing, unless a source is named.

| Product | What it does | Price and business model | Platforms and adapter | Ratings | Common complaints | What it does better than Otto v1 |
| --- | --- | --- | --- | --- | --- | --- |
| FIXD | Reads and clears engine codes, shows live data, sends maintenance reminders, keeps a logbook, and has a used car Buyer's Guide. Premium adds AI Mechanic chat, human mechanics by phone, repair cost estimates, and vehicle history reports [2]. | Sensor $59.99 [1]. A $19.99 promotional price is also reported [3]. Premium is $99.99 a year, $12.99 a month, or $7.99 a week (App Store). Hardware plus subscription. | Android and iOS. Own hardware. | Play 4.0 (30.3K). App Store 4.6 (26K). | Premium charged after a trial the buyer did not mean to start. Features behind Premium, such as the emissions check. The app asks for the VIN and sensor again. | Voice and chat AI are live. Human mechanics answer the phone. It clears codes and shows live data in the free app [2]. It is on iOS. |
| BlueDriver | Reads and clears codes, shows Mode 6 results, smog readiness, and freeze frames, and builds Repair Reports from a database of real fixes (Play). | Sensor $99.95 [3]. "No subscription required" (Play). One-time hardware. | Android and iOS. Own hardware. | Play 3.5 (17.3K). App Store 4.6 (13.8K). | Version 8.0 in April 2025 forced an account, and a guest option came later [5] (search). A 2026 update broke connections for some users (Play). | No subscription. Repair advice comes from recorded fixes, not from a model. Clears codes. iOS. |
| Carly | Reads all modules, codes features, checks a used car for mileage tampering, and sells repair guides as "Smart Mechanic" (Play, [6]). | Scanner $89.80. Yearly licence $68.89 to $98.89 for one brand, $109.88 for all brands [6]. Hardware plus yearly licence. | Android and iOS. Own hardware. | Play 3.7 (34.9K). App Store 4.6 (9.9K). | Renewals and refused refunds (search). Buyers of the old paid version lost it. Adapters that do not connect. | Manufacturer-level diagnostics and coding. Mileage tamper check. iOS. |
| OBDeleven | Diagnostics, one-tap coding, alerts for new codes while the device stays plugged in, trip tracking, maintenance reminders, and a used car inspection with a PDF report [7]. | Free tier. PRO from €59.99 a year. ULTIMATE from €189.99 a year. Device with 200 credits from €114.99 [7]. Hardware plus subscription plus credits. | Android, iOS, CarPlay, and Android Auto. Own hardware. | New app: Play 4.2 (5.0K), App Store 4.3 (1.8K). Old app: Play 4.5 (48.1K). | Credits for small jobs. Plans changed for buyers of a lifetime plan. Slow start-up. | Licensed by five carmaker groups. Coding. Passive alerts. CarPlay and Android Auto. It says 6 million vehicles have connected [7]. |
| Carista | Diagnostics, customisation, and service procedures. It added AI explanations of fault codes in December 2025 (App Store). | Pro subscription $109.99 for 12 months, $60.49 on sale [8]. Own scanners. | Android and iOS. Carista scanners. Other adapters were not checked. | Play 4.1 (21.1K). App Store 4.6 (4.4K). | The price rose several times. A subscription for one small job. | Customisation and service resets. iOS. |
| Torque Pro | Gauges, logging, and code reading and clearing. | $4.95 once (Play). | Android only. Any ELM327 Bluetooth adapter. | Pro: Play 4.0 (81.5K). Lite: Play 3.6 (50.5K), over 10 million downloads. | Pro was last updated on 2025-02-03 and Lite on 2018-01-13 (Play). Long setup. Layouts reset. | Live gauges, logging, and custom sensors for a one-time $4.95. |
| Car Scanner ELM OBD2 | Codes, live data, and dashboards. | Free with ads. On iPhone, Pro is $4.99 a year or $7.99 once [3]. | Android and iOS. Any ELM327 adapter, Bluetooth or Wi-Fi. | Play 4.7 (377K), over 10 million downloads. App Store 4.8 (33.6K). | The reviews shown on the listing are positive. No sample of critical reviews was taken. | The largest generic app by ratings. Nearly free. Clears codes. Live data. iOS. |
| OBD Fusion | Codes, live data, and logging, with paid packs of manufacturer data. | $5.99 on Android and $9.99 on iPhone. A pack for one make and model year is $14.99 [3]. | Android and iOS. Any ELM327 adapter. | Play 4.7 (3.3K). App Store 4.7 (19.7K). | The app freezes. Support does not answer. | Manufacturer data for a one-time price. iOS. |
| BimmerCode and BimmerLink | Coding and diagnostics for BMW, MINI, and Toyota Supra. | In-app purchases of $19.99 to $49.99 and $9.99 to $39.99 (Play). | Android and iOS. A list of supported third-party adapters. | Play 4.2 (12.2K) and 4.2 (5.8K). App Store 4.7 (21.9K) and 4.7 (10.1K). | Does not work on the newest BMW software. Coding with side effects. | Deep coding for one brand. |
| Innova RepairSolutions2 | Codes with fixes verified by ASE technicians, a full vehicle scan, predicted repairs, and recalls. Maintenance information works with no tool (Play). | Innova 1000 dongle $99.99 (search) with no subscription [9]. A MOTOR report for one VIN is $14.99 a month or $29.99 a year [3]. | Android and iOS. Own hardware. | Play 4.7 (28.6K). App Store 4.8 (41.8K). | Slow. Drops the connection. | Verified fixes. Sold in parts stores such as AutoZone and O'Reilly (Play review, search). No subscription. |
| Autel MaxiAP AP200 | Full-system diagnostics and 19 service functions (Play). | Dongle $59.00 (search) [18]. One make is free, and each further make is an in-app purchase. | Android and iOS. Own hardware. | Play 2.1 (2.75K). App Store 2.2 (167). | Updates break the app. It needs the internet. | Service functions such as brake and tyre-sensor resets. |
| TOPDON TopScan and ThinkDiag+ | Full-system and bidirectional diagnostics. ThinkDiag+ added "AI Vehicle Insights" in October 2026 (App Store). | TopScan yearly updates $49 to $129 after the first year (search) [17]. ThinkDiag 2 about $145 to $159, with a renewal near $100 a year (search, sources disagree) [19]. | Android and iOS. Own hardware. | TopScan: Play 3.2 (1.4K). ThinkDiag+: Play 4.2 (11.1K), App Store 4.5 (4.5K). | Failed connections. A yearly fee for functions the hardware already has. | Bidirectional tests. |
| OBDLink app | Diagnostics for OBDLink adapters, with paid manufacturer data. | Free app. OBDLink CX $79.95 and MX+ $139.95, read on 2026-12-11 for [the transport recommendation](obd-adapter-transport.md). | Android and iOS. OBDLink adapters only. | Play 4.7 (21.4K). App Store 4.8 (13.4K). | A review reports $9.99 a year for each make of enhanced data. | The adapter Otto already recommends. |

Infocar (Play 4.0, 28.4K reviews, over 10 million downloads) and OBD Auto Doctor (Play 4.3, 30.2K reviews) are two more generic ELM327 apps with paid upgrades.

## AI and voice car assistants

| Product | What it does | Voice | Reads the car | Price | Platforms | Scale | What it does better than Otto v1 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| FIXD AI Mechanic | Chat with suggested next steps that open other FIXD tools, and the AI Mechanic Hotline (App Store). | Yes. Version 26.17 of 2026-07-22 lists "improved voice reliability, visual call states, transcripts, and photo support". Version 26.16 lists "conversational interruptions". Both notes describe improvements, so the hotline is older than these versions. A competitor's review reads the release notes the same way (search) [21]. | Yes, with the FIXD sensor. | Chat is in Premium, $99.99 a year [2]. Whether the voice hotline needs Premium is not stated (inferred: it does). | Android and iOS. | See FIXD above. | It ships today, inside an app with over 1 million Play downloads. A human hotline backs it. |
| OBDAI | An assistant named ARIA reads codes, live data, and freeze frames, takes photos, keeps a vehicle memory, and looks up recalls [10]. | Yes. Push-to-talk came on 2026-06-22 and a hands-free mode on 2026-07-28 (App Store). | Yes. ELM327 over Bluetooth, Wi-Fi, or USB (search). Its PRO and Ultra tiers read manufacturer modules [10]. | App: $9.99 a month or $99.99 a year (App Store). Kit with its own adapter: $149.99 for the first year, then $115.99 a year [10]. | Android, iOS, and Windows. | Play 4.1 (82 reviews), over 10,000 downloads. App Store 4.7 (20). | Hands-free voice, photos, memory, code clearing, and live data are all live. |
| Mike: AI mechanic agent | Reads codes and live data, runs a health check, keeps scans, and stores service records with receipt photos (App Store). | Yes. Hands-free, with a voice that runs on the phone (App Store). | Yes. A Bluetooth OBD2 adapter, sold separately. | Pro $19.99 and $199.99. Unlimited $99.99 and $999.99. The listing does not name the periods (inferred: monthly and yearly). | iOS 18 only. | App Store 5.0 from 1 rating. First version 2026-07-01. | Its spoken voice runs on the phone, so it pays no text-to-speech vendor (inferred). |
| MECH AI | An AI mechanic for typed questions and photos, repair guides, recalls, a garage, and code reading (Play). | Not in the listing. | Yes. Reads codes and the VIN free over a BLE or Wi-Fi ELM327 adapter. "It never clears codes" (Play). | Free tier. Plus $7.99 a month or $66.99 a year. Premium $19.99 a month [4]. | Android, iOS, and web. | Play 4.2 (1.1K reviews), over 100,000 downloads. App Store 4.1 (146). | Seven languages. Repair guides and diagrams. It announced its own OBD2 reader on 2026-11-05 (App Store). |
| CarSense | Explains each code with a severity and a verdict of safe to drive, limp home, or stop driving. Sells pre-purchase inspections (Play). | Reads a diagnosis aloud in the free tier. Chat is in Pro. | Yes. BLE ELM327. | Free for 1 AI diagnosis a month. Pro in-app purchases of $5.99 to $49.99 (Play). | Android. | Over 10 downloads. | A drive or stop verdict on every code. |
| SPARQ AI | A health score, trouble codes, and breakdown predictions (Play). | Not in the listing. | Yes. The adapter it needs was not checked. | Not checked. | Android and iOS. | App Store 4.7 (375). Play: over 100 downloads. | Not assessed. |
| Carista, ThinkDiag+, and OBDeleven | Each added an AI summary to an existing tool: fault code explanations, vehicle insights, and a lookup of likely issues for a used car by make, model, year, and mileage (App Store, [7]). | No. | Yes. | Inside each product's plans. | Android and iOS. | See the table above. | Manufacturer data feeds the summary. |
| ChatGPT | General assistant. Takes photos. A voice mode runs in CarPlay on iOS 26.4 or later, on every plan [11]. | Yes. | No. In CarPlay it "cannot access maps, vehicle information, or live location" [11]. | Free. Go $8 and Plus $20 a month [4]. | Android, iOS, web, and CarPlay. | Not checked. | Free voice that many drivers already have. |
| Gemini | General assistant on the phone, in Android Auto (search) [13], and in cars with Google built-in. In those cars it "draws directly from manufacturer-provided owner's manuals" [12]. | Yes. | Not through OBD. Detail "varies by brand and model" [12]. | Free with limits. AI Plus $4.99 and AI Pro $19.99 a month [4]. | Android, iOS, Android Auto, and cars with Google built-in. GM was first, in English in the US, and its rollout had started by 2026-04-30 [12]. | Not checked. | It is built into the car, needs no adapter, and knows the owner's manual. |
| Carmaker assistants | Mercedes and Volkswagen use ChatGPT, Tesla uses Grok, and BMW is adding Alexa+ (search, sources that disagree on details) [23], [24]. | Yes. | The carmaker's own data. No source read here says that one explains trouble codes. | Bundled or by subscription. Not checked. | In the car. | Not checked. | Built in. |
| Mechy, Carmy AI, and Wrenchit AI | AI repair help with no adapter. The user types a code or sends a photo or a sound [4]. | Not stated. | No. | Mechy $9.99 a month or $79 a year. Carmy AI from $20 a month. Wrenchit AI sells credit packs from $5 [4]. | Web, and for Mechy also phones. | Not checked. | Step-by-step repair guides. |

Complaints about these products come from the reviews shown on each Play listing.

- **FIXD.** See the first table. No review shown on the listing mentions the AI Mechanic Hotline.
- **OBDAI.** The adapter does not connect: "Couldn't get it to connect. Other apps can still connect." A second reviewer could not change the units.
- **MECH AI.** The price for occasional personal use, and a wiring diagram that did not match the car.
- **Mike and CarSense.** Too few reviews to show a pattern.
- **SPARQ AI, ChatGPT, Gemini, and the carmaker assistants.** No reviews were sampled. A UK survey reports limits in ChatGPT's repair advice (search) [14].

The comparison sites [3] and [4] belong to Winding AI, which makes Mechy. Their prices were used only where the vendor's own page was not opened.

## Maintenance and logbook apps

| Product | What it does | Price and business model | Platforms | Ratings | Common complaints | What it does better than Otto v1 |
| --- | --- | --- | --- | --- | --- | --- |
| CARFAX Car Care | Service history, service reminders, recall alerts, repair cost estimates, shop reviews, and the car's value (Play). | Free, with in-app purchases of $49.99 to $119.99 (Play). Those are CARFAX history reports (inferred). | Android and iOS. | Play 4.7 (43K). App Store 4.8 (129.7K). The listing claims over 30 million drivers. | No web access. Cars do not move to a new phone. Frequent sign-in. | Free. Recall alerts, the car's value, and reviews of nearby shops. |
| Drivvo | Fuel, expenses, and service log with reminders, for personal cars and fleets (Play). | Free for personal use. On iPhone, from $0.99 a month up to $49.90 a year [3]. | Android and iOS. | Play 4.3 (117K), over 5 million downloads. App Store 4.7 (1.0K). | A crash after years of use. A reviewer asks for receipt uploads and OBD2 diagnostics in the same app. | Fuel and cost tracking. Fleet plans. |
| Fuelly and aCar | Fuel economy and service log. Fuelly bought aCar. aCar's listing says that later this year it "becomes the all-new Fuelly, rebuilt from the ground up" (Play). | Premium $0.99 a month or $7.99 a year [3]. | Android (aCar) and iOS (Fuelly). | aCar: Play 2.0 (21K). Fuelly: App Store 4.7 (29.8K). | aCar forced a login and dropped paid licences. The Fuelly iPhone app was last updated on 2024-06-03 (App Store). | A long fuel history for existing users. |
| Simply Auto | Mileage, fuel, and service log with cloud sync. | In-app purchases of $1.49 to $29.99 (Play). | Android and iOS. | Play 4.5 (24.5K). App Store 4.1 (876). | Last updated on 2024-10-10 on Android and 2022-03-24 on iPhone. Support does not answer. Sync between drivers fails. | Nothing current. |
| Fuelio | Fuel log, costs, and fuel prices. Owned by Sygic. | In-app purchases of $4.99 to $15.99 (Play). | Android and iOS. | Play 4.2 (136K), over 5 million downloads. | Reminders from archived vehicles. | Fuel prices and route logging. |
| AUTOsist | Fleet maintenance records and inspections. | In-app purchases of $9.99 to $49.99 (Play). | Android and iOS. | Play 3.8 (478). | None stood out in the reviews shown. | Fleet inspection forms. |

FIXD belongs in this table too. Its December 2026 releases fill logbook entries from a receipt photo and share the logbook as a PDF (App Store, Play).

## Other products close to Otto

| Product | Why it is close | Price | Source |
| --- | --- | --- | --- |
| FIXD Mechanic Hotline | A human mechanic on the phone, for Premium members. | Inside Premium. | [1], [2] |
| JustAnswer | Chat or a call with a human expert, mechanics included. | A reviewer reports $2 up front and then $67 a month. Not confirmed on a price page. | Play, 3.8 (11K) |
| RepairPal, Openbay, and YourMechanic | Free repair price estimates, and booking with a shop or a mobile mechanic. | Free estimates. | [3] |
| Bouncie and Vyncs | A cellular dongle that tracks the car and reports codes without the phone. | Bouncie about $89.99 plus about $9 a month. Vyncs from about $99.99 a year. | search [20], sources disagree |
| FIXD Guardian | FIXD's own cellular sensor, with geofences, speed alerts, and trip history. | Not checked. | App Store |

## What Otto v1 would do better

Each item is a plan, not a measured result.

- **Any BLE adapter.** Otto works with an OBDLink adapter or a cheap ELM327 clone. Most of the hardware vendors above name only their own adapter. Among the AI apps, OBDAI, Mike, MECH AI, and CarSense also accept generic adapters.
- **A call, not a chat window.** Otto picks up with a recorded line, targets a 1,000 ms average turn, and stops when the user interrupts. No competitor's turn time was measured for this page.
- **Follow-up across calls.** Otto remembers open issues for each car and raises them on the next call. OBDAI lists a vehicle memory, and FIXD keeps chat history. No listing read here describes an assistant that opens the call with a follow-up.
- **No audio kept, and a plain rule for transcripts.** Otto keeps the text of each call and no audio. It deletes each transcript after 1 year, and a switch turns off training use, as [decided on 2026-12-12](../open-decisions.md). BlueDriver's forced account drew a public complaint page [5]. No competitor's retention policy was read for this page, so this is a difference only where a competitor keeps more.
- **One assistant for the whole household garage.** Otto switches cars by name in a call. FIXD and MECH AI also keep several vehicles.
- **A build card to share.** No listing read here has one.

Photo diagnosis, a used car mode, recalls, and a logbook are not differences. FIXD, OBDAI, MECH AI, or OBDeleven already has each of them.

## What competitors do better

Each row is a feature that the v1 requirements leave out or do not mention.

| Feature Otto v1 lacks | Who has it | Where Otto stands |
| --- | --- | --- |
| Clearing codes | Every OBD product in the first table. FIXD does it in the free app [2]. | Out of scope for v1. The safety limits decision comes first. |
| Live data and gauges | Torque Pro, Car Scanner, OBD Fusion, FIXD, OBDAI, and Mike. | Out of scope for v1. |
| Manufacturer codes: ABS, airbag, transmission, and body | BlueDriver, Carly, OBDeleven, Carista, Autel, TOPDON, and OBDAI's paid tiers. | Out of scope for v1. The data sources decision is open. |
| Fixes drawn from recorded repairs | BlueDriver and Innova. | Not planned. Otto's advice comes from the model. |
| A human mechanic as a fallback | FIXD and JustAnswer. | Not planned. |
| Repair cost estimates and a shop handoff | FIXD, CARFAX Car Care, and RepairPal. | Not in the requirements. |
| Used car checks beyond a scan: mileage tampering, recently cleared codes, vehicle value, and a history report | Carly, OBDeleven, and FIXD. | Buying mode uses the scan, the readiness monitors, and the recalls. Readiness monitors do show a recent clear (inferred). |
| An emissions test answer | FIXD's emissions precheck, BlueDriver's smog check, and OBDeleven. | Otto reads the readiness monitors but the requirements do not turn them into a pass or fail answer. |
| iOS | Every product above except Torque. CarSense was found on Android only. | After v1. |
| CarPlay and Android Auto | OBDeleven, ChatGPT, and Gemini. | Not planned. v1 works when the car is parked. |
| Service history that fills itself | CARFAX Car Care. FIXD reads receipt photos. | The user ticks items and attaches receipts. |
| Other languages | MECH AI has seven. | English only (inferred from the requirements). |

## Market gaps

Each gap names the complaint evidence behind it.

1. **A plain price for AI help.** FIXD reviewers describe a charge they did not expect: "I didn't even knowingly sign up for premium" (Play). A search summary reports the same pattern in Trustpilot reviews and on a review site [22]. OBDeleven reviewers object to credits "for simple stuff" (Play). A MECH AI reviewer wants "a couple bucks a month" for occasional personal use (Play).
2. **A voice mechanic for the adapter the user already has.** Car Scanner, Torque Lite, and Infocar each pass 10 million Play downloads, so generic adapters are common (inferred). None of the three lists AI or voice. The voice product with scale, FIXD, needs its own sensor.
3. **A connection that works the first time.** This is the top one-star theme for new and old products alike: OBDAI ("Couldn't get it to connect"), TopScan ("Connects occasionally"), BlueDriver after a 2026 update, Infocar ("keeps disconnecting"), and the OBDLink app (all Play).
4. **A logbook that is maintained and that the owner controls.** aCar, Simply Auto, and the Fuelly iPhone app are stale or resented. Fuelly says a rebuilt app is coming, so this gap may narrow (Play). CARFAX Car Care reviewers cannot move a car to a new phone and have no web access (Play).
5. **No forced account.** BlueDriver made an account mandatory in April 2025 and then added a guest option [5]. Reviewers of aCar and CARFAX Car Care complain about forced or repeated sign-in (Play).
6. **Help for people who need it twice a year.** The subscriptions above bill yearly for a tool many owners open only when a light comes on (inferred from the reviews in gap 1).

Two caveats apply. Reddit could not be searched from this session, so store reviews and one wiki stand in for forum threads. Store reviews also skew to the angry and the delighted.

## Pricing norms

| Model | Examples | Price |
| --- | --- | --- |
| One-time app, any adapter | Torque Pro, OBD Fusion, Car Scanner Pro | $4.95 to $9.99 |
| One-time hardware, free app | BlueDriver, Innova 1000 | About $100 |
| Hardware plus subscription | FIXD, Carly, OBDeleven, Carista | $60 to $90 for hardware, then $60 to $110 a year |
| AI app with your own adapter | MECH AI, OBDAI, Mike | $8 to $20 a month, or $67 to $200 a year |
| General AI assistant | ChatGPT, Gemini | Free, or $5 to $20 a month |
| Logbook | CARFAX Car Care, Fuelly, Drivvo | Free to $50 a year |

- Reading and explaining a code is free in FIXD, MECH AI, Car Scanner, and the BlueDriver app. Charging for it would be above the market.
- AI chat and voice sit in a paid tier where the tier was stated. FIXD puts AI chat in Premium [2], CarSense puts chat in Pro (Play), and OBDAI lists voice under Premium [10].
- Otto's own cost is about $0.072 a call, or $0.72 a user each month at 10 calls, by [the running costs estimate](running-costs.md). The AI apps charge 11 to 28 times that each month (estimate: $7.99 and $19.99 divided by $0.72).

## Risks

- **A large vendor adds voice AI.** This has happened. FIXD had it live by July 2026. BlueDriver, Carly, Car Scanner, OBD Fusion, and Innova show no AI or voice in their last 25 App Store release notes, and any of them could add it.
- **The platform owns the conversation.** Gemini is in Android Auto and in GM cars, and ChatGPT is in CarPlay. Neither reads trouble codes today [11], [12]. If Google gives Gemini the car's diagnostic data in cars with Google built-in, no adapter is needed (inferred, not announced).
- **Adapter lock-in.** The vendors with the most users sell their own sensor, so their users must buy a second adapter to try Otto, unless Otto can talk to the first one. One review reports that the FIXD sensor works with a generic app (search, the page was not identified, not verified).
- **No hardware of Otto's own.** FIXD and Innova reach buyers through the sensor on a store shelf. Otto depends on adapters it does not control, and clones vary.
- **Carmaker gateways.** On Stellantis cars from 2018, a generic scanner reads codes but often cannot clear them without an authorised tool (search) [16]. v1 only reads. Clearing codes in v2 meets this limit.
- **Carmaker data APIs.** Two searches gave a partial picture. The EU Data Act lets a car's user send the car's data to a third party of their choice, and Mercedes-Benz runs an interface of that kind for business users in the EU (search) [25]. Smartcar sells one interface across many makes, with pricing by quote. One listing says that its trouble code reads cover GM brands (search, a third party's summary) [26]. No source found here shows a carmaker interface that gives a consumer app the trouble codes of most cars. If one appears, an app could read codes with no adapter (inferred).
- **A newer OBD standard.** OBDAI's listing says that it reads cars that use SAE J1979-2, also called OBDonUDS, which it calls "the newer emissions diagnostic standard" (Play). A search summary adds that some 2025 and 2026 cars answer only that way, and that 2027 models must (search, not confirmed). Whether `shared/obd` reads those cars was not checked.
- **Wrong advice.** A UK survey found that 16% of drivers had used a tool such as ChatGPT for a car problem in the past year, and the same firm reported limits in the answers (search, the page refused to open) [14]. Otto's safety limits are an open decision.
- **Investor attention is elsewhere.** A search for 2026 funding found rounds for shop and dealer tools only, such as a $10 million round for a vehicle inspection service [15]. No consumer AI mechanic round turned up (search). This cuts both ways: fewer funded rivals, and less proof that consumers pay.

## Recommendations for v1

These are proposals, ranked by how much the evidence supports them.

1. **Test FIXD's AI Mechanic Hotline and OBDAI's hands-free mode before Checkpoint 2 is called done.** Use the same car and the same fault. Record the turn time, whether the answer uses the live codes, what each one remembers on a second call, and how each handles a photo and an interruption. Evidence: both products ship voice today (App Store). Otto's 1,000 ms gate only matters if it beats them.
2. **Lead with "works with the adapter you have".** Test Otto with a FIXD sensor and with the clones that the generic apps recommend, and publish the list. Evidence: gap 2, and the lock-in risk above.
3. **Settle the price model before testers outside the team see Checkpoint 2.** One option is free scans and written explanations, with voice calls in a paid plan that has no trial that renews by itself. Evidence: the pricing norms, gap 1, and Otto's cost per call. The business model is an open decision.
4. **Make the first connection the headline promise.** The requirements already target 19 of 20 reads on each car and adapter. Say the supported adapters and the result in the store listing. Evidence: gap 3.
5. **Answer "will it pass an emissions test?" from the readiness monitors.** Otto reads them in Checkpoint 1. FIXD lists its emissions precheck under Premium [1], and a reviewer complains about that (Play).
6. **Let a user scan a car before signing in.** Evidence: gap 5. This touches the 2026-12-11 ruling that users sign in with Google or Apple, so it is Kevin's call whether sign-in can come after the first scan.
7. **Import a logbook from a CSV file.** Fuelly, aCar, and Drivvo users hold years of records in apps they complain about. Evidence: gap 4. The export formats of those apps were not checked.

## Recommendations for v2

1. **Clear codes, behind a safety flow.** Every OBD product above does it, and FIXD does it free. It needs the safety limits decision.
2. **Live data and spoken alerts.** Kevin ruled on 2026-12-11 that Otto alerts the driver to a new code or an unsafe value. OBDeleven and FIXD already sell passive alerts.
3. **iOS.** Every large competitor except Torque is on iPhone. FIXD has 26K App Store ratings beside 30.3K Play reviews.
4. **Manufacturer-specific codes.** This is what BlueDriver, Carly, and OBDeleven charge for. It needs a licensed data source or work on the manufacturer protocols, and the data sources decision is open.
5. **Repair cost estimates and a shop handoff.** FIXD, CARFAX Car Care, and RepairPal all end the diagnosis with a price and a shop. This is also where a referral fee could come from (inferred).
6. **CarPlay and Android Auto.** OBDeleven, ChatGPT, and Gemini are there. It depends on the safety limits for a moving car.
7. **A log review for people who tune their cars.** Three small web tools review HP Tuners logs with AI, and none has voice (search). [The power-user tooling proposal](../proposals/power-user-tooling.md) plans a demand check that needs no code.

Not proposed: Otto's own adapter, a human mechanic hotline, and coding or customisation. Each needs stock, staff, or carmaker licences that a team of this size does not have (inferred).

## What Kevin must decide

- **Where Otto stands.** Head-on against FIXD as the better voice mechanic, or first in a group that FIXD does not serve, such as owners of generic adapters or enthusiasts.
- **The price model**, which [the open decisions](../open-decisions.md) list as not discussed.
- **Whether sign-in can wait** until after the first scan.
- **Whether to spend about $43 to $83** on a FIXD sensor, one month of FIXD Premium, and one month of OBDAI for the test in recommendation 1 (estimate from the prices above).

## What was not checked

- Reddit and most forums. The search tool cannot reach Reddit.
- The turn time and answer quality of any competitor's voice mode.
- Whether FIXD's AI Mechanic Hotline needs Premium, and how FIXD limits its use.
- Prices marked "search", and the pages that refused to open: BlueDriver's store, TOPDON, Autel, Trustpilot, and AM Online.
- Markets outside the US. OBDeleven's prices are in euros because its page gives them that way.
- Carmaker data APIs beyond the two searches listed below, market size reports, and the Otto trademark.
- Critical reviews of Car Scanner, which has the highest rating in the category.

Searches on 2026-12-12 looked for shutdown, acquisition, and price-change news for these products: FIXD, BlueDriver, Carly, OBDeleven, Carista, Torque, Car Scanner, OBD Fusion, BimmerCode, Innova, Autel, TOPDON, ThinkDiag, OBDAI, MECH AI, SPARQ AI, Mechy, CARFAX Car Care, Drivvo, Fuelly, aCar, Fuelio, and Simply Auto. The searches ran in batches of several names. A search that finds nothing does not prove that nothing happened. They found these items.

- aCar is to become a rebuilt Fuelly app later this year (Play).
- A third-party site reports that OBDeleven subscriptions renew by card from 2026-09-15 (search, not confirmed on OBDeleven's pages).
- One report site says that Launch bought Innova's diagnostic division. A second search did not confirm it.
- BlueDriver's price was unchanged at $99.95 when a comparison site checked it on 2026-10-22 (search).

No shutdown or acquisition turned up for the other products. No news search ran for Mike, CarSense, MechanicAI, Carmy AI, Wrenchit AI, Infocar, OBD Auto Doctor, the OBDLink app, AUTOsist, JustAnswer, RepairPal, Openbay, YourMechanic, Bouncie, Vyncs, ChatGPT, or Gemini.

## Searches behind the "none found" claims

Each search ran on 2026-12-12.

- "AI mechanic app talk to your car voice OBD2 adapter 2026"
- "OBD scanner app adds AI assistant voice 2026 TOPDON ThinkCar Innova Autel BlueDriver AI"
- "FIXD AI mechanic chat feature launch OR lawsuit OR acquisition 2026"
- "OBD2 scanner app company acquired OR acquisition OR shut down OR discontinued 2026", with seven product names
- "AI mechanic startup raises funding 2026 consumer car diagnostics app OBD seed round"
- "Innova Electronics acquired Launch Tech OR acquisition 2026 OR 2025"
- "2026 news acquired OR shut down OR price increase OR discontinued", with OBDAI, MECH AI, SPARQ AI, and Mechy
- "2026 news CARFAX Car Care app changes OR discontinued, Drivvo acquired, Fuelio Sygic, Simply Auto app abandoned, Fuelly aCar shutdown OR pricing"
- "Fuelly OR Fuelio OR Simply Auto OR aCar app 2026 shut down OR discontinued OR acquired OR subscription price change"
- "2026 news Innova Electronics OR Autel OR TOPDON OR Thinkcar acquisition OR ban OR tariff OR subscription price change scan tools"
- "Car Scanner ELM OBD2 OR OBD Fusion OR BimmerCode OR Carista OR Carly OBD 2026 acquired OR acquisition OR price increase OR subscription change OR discontinued"
- "OBDeleven subscription auto-renew change 2026 OR credits price change", with BlueDriver, FIXD, TOPDON, Autel, Thinkcar, and Innova
- "connected car data API third-party app access 2026 Smartcar pricing consumer apps EU Data Act vehicle data diagnostic trouble codes API carmakers"
- "Smartcar API pricing 2026 diagnostic trouble codes endpoint supported brands consumer app"

The claim "no AI or voice in the release notes" means that the last 25 entries of the product's App Store version history have none of the words AI, voice, chat, assistant, GPT, speak, or talk.

## Store listings

A Google Play address is `https://play.google.com/store/apps/details?id=` followed by the id. An App Store address is `https://apps.apple.com/us/app/id` followed by the number. App Store rating counts and update dates also come from Apple's search service at `https://itunes.apple.com/search`.

| Product | Google Play id | App Store number |
| --- | --- | --- |
| FIXD | `com.fixdapp.two` | 957168651 |
| BlueDriver | `com.lemurmonitors.bluedriver` | 445403397 |
| Carly | `com.iViNi.bmwhatLite` | 467344155 |
| OBDeleven, new and old | `com.voltasit.obdeleven.basic`, `com.voltasit.obdeleven` | 1643119107 |
| Carista | `com.prizmos.carista` | 954363569 |
| Torque Pro and Lite | `org.prowl.torque`, `org.prowl.torquefree` | None |
| Car Scanner ELM OBD2 | `com.ovz.carscanner` | 1259933623 |
| OBD Fusion | `OCTech.Mobile.Applications.TouchScan` | 650684932 |
| OBDLink | `OCTech.Mobile.Applications.OBDLink` | 879636351 |
| BimmerCode, BimmerLink | `de.appomotive.bimmercode`, `io.sgsoftware.bimmerlink` | 1130787459, 1065360416 |
| Innova RepairSolutions2 | `com.innova.rs2` | 1462864362 |
| Autel MaxiAP200 | `com.autel.maxiap200.autelap` | 1338602548 |
| TOPDON TopScan | `com.topdon.diag.topscan` | Not read |
| ThinkDiag+ | `com.us.thinkdiag.plus` | 1483420979 |
| Infocar | `mureung.obdproject` | 1447599519 |
| OBD Auto Doctor | `com.obdautodoctor` | 908897183 |
| OBDAI | `com.ontarioanalytics.obdai` | 6741182859 |
| Mike: AI mechanic agent | None | 6785252353 |
| MECH AI | `app.mechai.mobile` | 6479862739 |
| CarSense | `com.carsense.app` | None |
| MechanicAI | Not read | 6771640479 |
| SPARQ AI | `com.sparq.diagnostics` | 6469515871 |
| CARFAX Car Care | `com.carfax.mycarfax` | 552472249 |
| Drivvo | `br.com.ctncardoso.ctncar` | 1206041425 |
| aCar, Fuelly | `com.zonewalker.acar` | 295905460 |
| Simply Auto | `mrigapps.andriod.fuelcons` | 893278325 |
| Fuelio | `com.kajda.fuelio` | 1487753318 |
| AUTOsist | `com.AutoSist.Screens` | 897916520 |
| JustAnswer | `com.justanswer.google` | Not read |

## Sources

"Opened" means the page was read for this page on 2026-12-12. "Search" means that only a search summary was read.

| No. | Page | Address | How read |
| --- | --- | --- | --- |
| 1 | FIXD home page | https://www.fixd.com/ | Opened |
| 2 | FIXD questions and answers | https://www.fixdapp.com/faq/ | Opened |
| 3 | Car repair app prices, 2026, by Winding AI. Its prices were read on 2026-11-16. | https://carrepairapps.com/car-repair-app-prices-2026/ | Opened |
| 4 | Best AI mechanic apps, by Winding AI, updated 2026-11-25 | https://bestaimechanic.com/ | Opened |
| 5 | Consumer Rights Wiki on BlueDriver's account requirement | https://consumerrights.wiki/w/BlueDriver_OBD2_scanner_now_requires_account_login_and_collects_data | Search |
| 6 | Carly's pricing guide for 2026 | https://www.mycarly.com/blog/carly/does-carly-scanner-require-a-subscription-complete-pricing-guide-2026/ | Opened |
| 7 | OBDeleven's fact page for AI tools | https://obdeleven.com/ai-info-page | Opened |
| 8 | Carista home page | https://carista.com/en | Opened |
| 9 | Innova 1000 product page | https://www.innova.com/products/carscan-mobile | Opened for the subscription claim. The price is from a search. |
| 10 | OBDAI site | https://obdai.app/ | Opened |
| 11 | OpenAI help: using ChatGPT in CarPlay | https://help.openai.com/en/articles/20001153-using-chatgpt-in-carplay | Opened |
| 12 | Android Authority, 2026-04-30, Gemini in cars with Google built-in | https://www.androidauthority.com/gemini-rollout-google-built-in-cars-3662425/ | Opened |
| 13 | 9to5Google, 2026-04-02, Gemini for Android Auto | https://9to5google.com/2026/04/02/gemini-for-android-auto-is-rolling-out-more-widely-but-not-everyone-is-happy-about-it/ | Search |
| 14 | AM Online on the FixMyCar survey | https://www.am-online.com/news/fixmycar-finds-limits-to-chatgpt-advice-on-car-repairs | Search. The page refused to open. |
| 15 | TechCrunch, 2026-07-16, a $10 million round for a vehicle inspection service | https://techcrunch.com/2026/07/16/sheryl-sandberg-leads-10-million-investment-in-ai-powered-vehicle-inspection-service/ | Search |
| 16 | Consumer Rights Wiki on secure gateway modules | https://consumerrights.wiki/w/Secure_gateway_module | Search |
| 17 | TOPDON TopScan product page | https://www.topdon.us/products/topscan | Search |
| 18 | Autel MaxiAP AP200 product page | https://www.autelonline.com/products/maxiap-ap200 | Search |
| 19 | A ThinkDiag 2 review | https://marketliva.com/thinkdiag-2-review/ | Search |
| 20 | A Bouncie and Vyncs comparison | https://hotairtag.com/bouncie-vs-vyncs/ | Search |
| 21 | PulsCar's FIXD review. PulsCar sells a competing product. | https://www.pulscar.io/blog/fixd-review | Search |
| 22 | TopCrate on FIXD | https://www.topcrate.com/articles/is-fixd-legit | Search |
| 23 | IEEE Spectrum on in-car AI assistants | https://spectrum.ieee.org/ai-enabled-vehicle-assistant | Search |
| 24 | Parseur on in-car AI assistants | https://parseur.com/blog/future-in-car-ai-assistants | Search |
| 25 | Mercedes-Benz developer page on third-party data access, and High Mobility on the EU Data Act | https://developer.mercedes-benz.com/products/3rd_party_data_access_eu_data_act/docs and https://www.high-mobility.com/blog/eu-data-act-one-year-on-what-it-actually-means-for-vehicle-data-access | Search |
| 26 | A marketplace listing for Smartcar, and Smartcar's documentation | https://www.fibric.io/integrations/c/cn-smartcar and https://smartcar.com/docs/getting-started/tutorials/webhooks-diagnostic | Search |
