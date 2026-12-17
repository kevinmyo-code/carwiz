# Proposal: Otto calls nearby shops for a quote

Kevin asked on 2026-12-17 for a plan to let Otto phone nearby mechanics for the user, after the example of Smitline. This page is that plan. Nothing here is built, and nothing here is decided. Every pick is a recommendation for Kevin, and [the open questions](#open-questions-for-kevin) list the calls that only he can make.

This page is not legal advice. A lawyer must review [the legal rules](#legal-rules-the-design-follows) before any call reaches a shop that is not a tester.

## What changes

After Otto explains what is wrong, the user can say "call a few shops for me". Otto finds repair shops near the user, shows what he will say and to whom, and waits for a yes. Otto's server then phones each shop with an AI voice. The voice says that it is an AI assistant that calls for a named customer, describes the car, the codes, and the symptoms, and asks for a price and the soonest slot. The user gets one card for each shop, and Otto can talk the user through the answers.

The feature fits Otto's positioning of 2026-12-17: Otto closes the loop. Today the loop ends at "a mechanic should look at this". With shop calls, the loop ends at a price and a slot.

## How the user sees it

1. **The ask.** The user asks in a call or taps **Get quotes** on a diagnosis. Otto may offer once, in his own words, when a diagnosis ends with "a shop should look at this". Otto never calls a shop without an ask.
2. **Where.** Otto asks for a ZIP code by voice when he has none. This plan asks for no location permission, because the product brief says that Otto collects what he needs by asking in the call. The ZIP code stays on the phone with the user's profile.
3. **The call sheet.** The screen shows up to three shops, and the facts that Otto will share: the user's first name, the car's year, make, model, and mileage, the trouble codes, and the symptoms in the user's words. The screen says that Otto shares no VIN, no phone number, and no address. The user can remove a shop or a line.
4. **The yes.** The user taps **Call these shops** or says yes. One yes covers that call sheet only. The consent, the call sheet, and the time are stored with the request.
5. **The wait.** Otto says that the calls take a few minutes and that he will tell the user when they finish. The user can keep talking to Otto or leave the app. A notification arrives when the last call ends. Google's version of this feature takes about 30 minutes and answers by email.
6. **The answers.** Each shop gets a card: the price or range that the shop said, the soonest slot, what the price includes, and the transcript one tap behind. Each card says "A phone estimate, not a binding quote". A shop that did not answer, declined, or could not be called says so in plain words. Otto can read the cards aloud and compare them.
7. **Booking.** Booking comes in a later phase. The user picks a card and a slot, and agrees to share a callback number with that shop. Otto calls back and asks the shop to hold the slot. Otto never approves a repair, a fee, or a payment.

A shop that Otto cannot call still gets a card with a **Call** button and a short script of what to say. This card is the fallback for a mobile number, an excluded state, or a shop on the block list, and it is the whole feature in phase 1.

Android and the iPhone get every phase together, under the parity rule.

## What Smitline does, and what Otto takes from it

Smitline is an Apache-2.0, self-hosted server from kaelorlabs. It places a call through Twilio or SignalWire, connects the call's audio to OpenAI's speech-to-speech model, and returns a typed result. The facts below come from its documentation, read on 2026-12-17. Its code was not read, because the GitHub API refused the request.

Otto takes these ideas.

- **A brief, not a script.** A call gets an objective, a list of questions, what the voice may agree to, and what the voice must not share.
- **The opening order.** The voice says who the call is for, then why, then that it is an AI. Smitline reports that most people hung up when the opening led with "AI assistant".
- **A checked disclosure.** The transcript is checked for the disclosure, and the result carries a `disclosureVerified` field.
- **A typed result.** The result has an outcome, an end reason, answers by question, the transcript, and an itemized cost.
- **Answering machine detection as a hint only.** Detection mistakes call screeners for voicemail.
- **Hold handling.** Smitline closes the voice session during a hold, because the session bills by the second.
- **Limits.** Calling hours, a do-not-call list, and a cap on calls per number.

Otto does not copy these parts.

- Smitline's do-not-call list belongs to one owner. Otto needs one list across all users.
- Smitline has no line-type check, so it cannot tell a shop's mobile number from a landline.
- Smitline has no caller ID trust work.
- Smitline's hold handling and phone-menu handling have not been tested on real calls, by its own account.
- Smitline runs on OpenAI. Otto stays on Gemini.

## Architecture

### Where the call runs

The phone never places the shop call. The server does, so the call does not depend on the phone's signal, the user's number is never shown, and one process can enforce every limit.

```
phone ── POST /v1/shop_calls ──▶ Rails ── checks, then a job ──▶ call bridge
                                   ▲                              │      │
                                   │                              ▼      ▼
phone ◀── result cards ────────────┴──── result ───────── telephony   Gemini Live
                                                           provider
                                                              │
                                                              ▼
                                                           the shop
```

- **Rails** keeps today's jobs and adds the shop call records. It finds the shops, runs every pre-call check, stores the consent, and serves the results. Rails holds the provider key and the lookup key, as it holds the Gemini key.
- **The call bridge** is a new, small process. For one call it holds two sockets: the provider's media stream and a Gemini Live session. It converts the audio between them, runs the brief, and posts the result to Rails.
- **The phone** gets a client in `shared/backend` and a tool that Otto can call. No audio from the shop call reaches the phone in phases 1 and 2.

### Why the bridge is its own process

Lightsail container services probably can hold the socket. A community answer on AWS re:Post gives the public endpoint a 60 second idle timeout, and a media stream sends a frame every 20 ms. The backend already keeps speech-to-text sockets open through that endpoint with a ping every 5 seconds. No AWS page gives a maximum connection lifetime, and nobody has measured one.

The risks are elsewhere. A deploy of Rails replaces the containers and would cut every live call. The Micro container has a quarter of a shared CPU, and audio conversion would share it with the API. A $5 a month Lightsail instance for the bridge avoids both. Phase 0 measures a 10-minute call before this pick stands.

### The voice on the phone line

This plan recommends a Gemini Live native audio session on the server for the shop leg. Kevin ruled on 2026-12-11 that Otto's own voice is a cascade and not the Live API. That ruling covers the call between the user and Otto, and this plan does not change it. The shop leg is a second voice path, so it is [an open question](#open-questions-for-kevin).

| | Gemini Live on the server | The cascade on the server |
| --- | --- | --- |
| Cost of the voice for a 3-minute call | About $0.04 | About $0.05, and about $0.07 from 2027-01-01, when the text-to-speech price doubles |
| Reply delay | Not measured on phone audio. Speech-to-speech models answer in well under a second in the vendor's material. | LEGION measured a median of 1.9 to 2.5 s to first audio. Otto's own gate is 1.0 s on wideband audio. |
| Barge-in | The model handles it, and the 4 Live model card names telephony voice detection. | Otto's turn logic would need tuning for 8 kHz audio and a stranger's speech. |
| New code | The audio bridge and the brief. | The audio bridge, the brief, and a server port of the phone's turn logic. |

A shop's front desk hangs up on dead air, so the reply delay decides this. Phase 0 measures both paths on a real phone line before any pick.

The bridge decodes the provider's 8 kHz mu-law audio and sends it to Gemini as PCM. Gemini answers in 24 kHz PCM, which the bridge filters, reduces to 8 kHz, and encodes. One Live session lasts 15 minutes without context compression, which covers a shop call.

### The brief and the result

The data shapes come first, because every other part reads or writes them.

`ShopCallRequest` is what the user approved:

- The car: year, make, model, engine when known, and mileage. No VIN.
- The codes, taken from the scan, with their standard descriptions. The model never retypes a code.
- The symptoms, in the user's words, as the call sheet showed them.
- The user's first name.
- The shops, up to three, each with a place id, a name, and a number.
- The consent: the time, and a hash of the call sheet text.

`ShopCallBrief` is what the voice gets for one shop. It is built by code from the request, not by a model:

- The objective: a price range for the diagnosis or the repair, and the soonest slot.
- The questions: the price, what the price includes, the diagnostic fee, the soonest slot, and how long the shop needs the car.
- What the voice may agree to: nothing in phase 2. In phase 3, a hold on one named slot.
- What the voice must not do: approve work, give a payment detail, give a detail that is not on the call sheet, or promote anything.

`ShopCallResult` is one of these outcomes, with the fields that each one needs:

| Outcome | Carries |
| --- | --- |
| `Answered` | The price as the shop said it, the soonest slot, what is included, and the transcript. |
| `Declined` | Whether the shop asked for no more calls. |
| `NotReached` | The reason: no answer, busy, voicemail, a phone menu with no way through, or a hold longer than the cap. |
| `NotCalled` | The reason: a mobile number, an excluded state, outside calling hours, on the block list, or over a cap. |
| `Failed` | The step that failed. |

Every result also carries `disclosureVerified`, the call's length, and its itemized cost. A failed call is never reported as "the shop had no slot".

The shop's words are untrusted input. The model that writes the summary reads the transcript as data, and the price on the card is quoted from the transcript, so that the user can check it in one tap.

### The voice's tools during a shop call

- `end_call`, with a reason.
- `press_keys`, for a phone menu. It never keys in anything from the "must not" list.
- `record_do_not_call`, when the shop asks for no more calls in any words.
- `note_answer`, which files an answer under its question as the shop gives it.

### Where the code goes

| Part | Place |
| --- | --- |
| The request, the brief, and the result types | `shared/model` |
| A `ShopCalls` port that Otto's tool uses, and the tool itself | `shared/voice` |
| The backend client behind the `Http` port | `shared/backend` |
| The call sheet and the result cards | `androidApp` and `iosApp`, after a spec in `design/cluster.md` that Kevin approves |
| The endpoints, the checks, the block list, and the records | `backend/` |
| The call bridge | A new folder, `callbridge/`, with its own build and CI job |
| The provider and the lookup source | One adapter each, behind a port, so that a vendor change touches one file |

A new tool declaration moves unrelated Gemini gates, as the 2026-12-16 gate runs showed. The pull request that adds Otto's `call_shops` tool runs every gate 5 times before and after.

## Finding the shops

The lookup source must give a name, a phone number, a category, and opening hours, and its terms must allow Otto to pass the result to a model and to a synthetic voice. Prices are list prices, read on 2026-12-17.

| Source | Price for 1,000 lookups | Phone, hours, rating | What the terms say |
| --- | --- | --- | --- |
| Foursquare open places data | Free, Apache 2.0 | Phone only | Otto may store it, index it, and pass it to a model. |
| Foursquare Places API | $15 for Pro, $18.75 for Premium, 500 free a month | Phone in Pro, hours and rating in Premium | The pricing page lists no caching or AI limits. |
| Google Places API | $35 at the tier with phone, hours, and rating, 1,000 free a month | All three | Section 3.2.3 bars use with text-to-speech, bars a product "substantially similar to" a Google feature, and limits caching. Google Search already phones auto shops for prices. |
| Yelp Places API | $7.99 to $14.99, by 2024 prices | All three | Caching for 24 hours only, and no "analysis". |
| OpenStreetMap | Free | Patchy | The public servers ban commercial apps. |

This plan recommends Foursquare: the open data as a server-side table of US repair shops, and the Places API for fresh numbers and hours on the shops that Otto is about to call. Google's terms rule Google out unless Google gives written permission.

Nobody has measured how well Foursquare covers independent mechanics. Phase 0 checks 20 shops near Kevin against it.

Two more sources are worth a look later. The CarScan repair cost API takes a VIN and a trouble code and returns a likely repair and its cost, so Otto could give a fair range before any call. RepairPal runs a partner program with a list of certified shops. Neither was tested.

## The telephony provider

| | Twilio | SignalWire | Telnyx |
| --- | --- | --- | --- |
| Outbound minute to a US number | $0.014 | $0.008 | $0.007 |
| Media stream minute | $0.0044 | $0.003 | $0.0035 |
| A phone number, each month | $1.15 | $0.50 | $1.00 |
| Answering machine detection, each call | $0.0075 | $0.006 | $0.002 |
| Line-type lookup, each number | $0.008 | $0.005 | $0.0015 |
| Stream audio | Mu-law at 8 kHz | Mu-law at 8 kHz, or PCM at 16 or 24 kHz | Mu-law, Opus, or PCM at 16 kHz |
| Keys for a phone menu | Yes, since 2026-12-03 | Yes | Yes |
| Telephony for a 3-minute call | $0.071 | $0.044 | $0.035 |

This plan recommends Twilio for the first build, behind a port. Twilio has the best-documented path to full caller ID attestation and to spam label repair, and a wrong spam label would sink the feature faster than 3 cents a call. SignalWire speaks nearly the same API, as Smitline shows, so a later move is one adapter.

Amazon Connect and hosted voice-agent products such as Retell, Vapi, and Bland cost $0.20 to $0.50 for the same call, and they would put a second vendor's voice and prompt in the middle of Otto. They are not recommended.

No provider policy that was read bans an AI voice. Twilio's policy requires the caller to state its identity and purpose at the start, to honor opt-outs, and to show an accurate caller ID.

### What a provider account needs

Every provider signs calls at the lowest attestation level until the account is vetted. Full attestation on Twilio needs an approved business profile, a trust product, and a number bought on Twilio. Spam label repair and branded caller ID need an EIN. So the feature needs a registered business behind Otto before the first call to a stranger. Otto has none on record in this repository.

## Costs

The arithmetic assumes a 3-minute call, in which the shop's audio streams for 3 minutes and Otto speaks for 1.5 minutes.

| Item | Cost |
| --- | --- |
| Twilio: 3 minutes out, 3 minutes of stream, one detection, one line-type lookup | $0.071 |
| Gemini Live: 3 minutes in at $0.005, 1.5 minutes out at $0.018 | $0.042 |
| One call | About $0.11 |
| One request to three shops, with the place lookups | About $0.40 |
| Fixed, each month: one number and the bridge instance | About $6 |

One unknown could raise the Gemini line: whether the Live API bills the session's earlier audio again on each turn. Phase 0 reads the real bill for ten test calls.

A request costs about 13% of a $3 monthly subscription, so the feature needs a cap. This plan proposes 2 requests a month for a subscriber and none on the free allowance, until Kevin sets prices.

## Legal rules the design follows

The research read the FCC's ruling, 47 CFR 64.1200, and the state statutes named below on 2026-12-16 and 2026-12-17. Law-firm summaries fill the rest. The list says what the design does, and a lawyer confirms or changes each line.

1. **Every call is an artificial voice call.** The FCC ruled in February 2024, in FCC 24-17, that an AI voice is an "artificial or prerecorded voice" under the TCPA. Damages are $500 a call, or $1,500 when willful.
2. **Otto calls landlines and fixed VoIP lines only.** The TCPA's consent rule covers every mobile number, even one that a shop lists as its business line. Rails checks the line type before every call. A mobile number gets the **Call** card for the user instead.
3. **Otto says who he is at the start.** The identification rule in 64.1200(b) covers all artificial voice messages, not only sales calls. The opening names Otto, the customer, and the purpose, says that the caller is an AI, and says that the call is transcribed. The voice gives a callback number when asked and at the close.
4. **Otto never pitches.** A request for a price is not telemarketing under the FCC's or the FTC's definitions. A pitch could make it telemarketing, so the brief bans one. A future referral fee from shops would need a new legal review.
5. **Otto calls only shops in allowed states.** The list goes by the shop's state. Indiana and Minnesota require consent or a live operator before any synthesized voice call. Google excludes those two and Louisiana, Montana, and Nebraska from its own calls to businesses, so Otto starts with the same five excluded. California's rule on automated calls may or may not cover a live AI agent, so California waits for the lawyer.
6. **Otto keeps no audio and says that the call is transcribed.** Thirteen states require every party's consent to a recording: California, Connecticut, Delaware, Florida, Illinois, Maryland, Massachusetts, Montana, Nevada, New Hampshire, Oregon, Pennsylvania, and Washington. California applies its rule to calls into California. Whether a live transcript counts as a recording is not settled, so the opening always says it. Keeping no audio matches Kevin's ruling of 2026-12-12 for Otto's own calls.
7. **Otto calls inside the shop's listed hours, and never before 9 a.m. or after 8 p.m. in the shop's time.** When the hours are unknown, Otto calls on weekdays from 9 a.m. to 5 p.m.
8. **Otto calls from his own number.** The number is bought from the provider and registered to Otto's business, and it is never the user's number. A person who calls it back hears who Otto is and how to stop the calls.
9. **One block list covers all users.** A shop that says "stop calling" in any words goes on the list during the call, and Rails checks the list before every call. Otto also publishes a web form and an email address for shops.
10. **The voice cannot commit the user.** It gets a price and, in phase 3, a hold on a slot that the user picked. It never approves work, a fee, or a payment.
11. **The card reports an estimate.** It quotes the shop's words and says "A phone estimate, not a binding quote".
12. **The shop hears only what the call sheet showed.** The user's yes is the permission that Apple's guideline 5.1.2 asks for before personal data goes to a third party. The privacy policy gets a new section, and the Play Data safety form and the App Store label name the shop as a recipient.
13. **The voice vendor may not use call audio for itself.** California privacy cases against AI call tools, such as Ambriz v. Google in 2025, turn on whether the vendor can use the call data. The Gemini API's paid terms must be read for this before launch.

The FCC proposed AI-specific disclosure rules in 2024. They are still a proposal, and the FCC's August 2026 agenda lists the next step as "undetermined".

### Limits against misuse

- Otto calls only numbers from the lookup source, in a car repair category. A user cannot type a number for Otto to call.
- A request holds at most 3 shops. A user gets 1 request for each car each day.
- A shop gets at most 1 call from one user in 7 days, and at most 2 calls from Otto in a day across all users.
- A call ends after 6 minutes, or after 2 minutes on hold.
- Otto leaves no voicemail in phase 2. He hangs up and reports "no answer".
- Otto calls no shop twice for the same request, and never calls back after a decline.

### What a lawyer must decide

1. Whether a call to a business landline needs no consent.
2. Whether California's rule on automated calls covers a live AI agent.
3. The list of allowed states, and whether Kentucky and Texas belong on it. Google excluded both in 2019.
4. Whether a live transcript is a recording in California, and the exact opening words.
5. Whether a hold that Otto places binds the user.
6. The privacy policy section and the store disclosures.

## Phases

Each phase ends at something that Kevin can try. A later phase starts only on his go.

### Phase 0: measure before building

No user sees this phase. It answers the questions that a test can settle.

- [ ] Kevin forms or names the business, and opens the provider account with a business profile.
- [ ] A lawyer answers the six questions above.
- [ ] A bridge prototype on a $5 Lightsail instance holds a 10-minute call to Kevin's own phone with no drop.
- [ ] Ten test calls to Kevin's phone, with Kevin as the shop, on Gemini Live and on the cascade. Pass: the median delay from the end of Kevin's words to Otto's first audio is under 1.0 s on the path that the plan picks. The real bill for the ten calls is within 30% of $0.11 a call.
- [ ] Foursquare returns 16 or more of 20 real repair shops near Kevin with the right number.
- [ ] The line-type lookup labels 10 known mobile numbers and 10 known landlines correctly.

### Phase 1: find shops and a call sheet, with no AI call

Otto finds nearby shops and shows a card for each, with a **Call** button and a script built from the diagnosis. The user makes the call. This phase carries no telephony risk, and every later phase needs its parts.

| Pull request | Depends on | Touches |
| --- | --- | --- |
| 1a. The lookup: a shops table, the Foursquare adapter, `POST /v1/shop_search` | Phase 0 | `backend/` |
| 1b. The types, the `ShopCalls` port, the `find_shops` tool, and the backend client | 1a | `shared/model`, `shared/voice`, `shared/backend` |
| 1c. Android: the shop cards and the script | 1b, and the UI spec | `androidApp/` |
| 1d. iPhone: the same cards | 1b, and the UI spec | `iosApp/`, `shared/ios` |

Checks: unit tests against a fake lookup, a call simulation in `tools/sims` in which the user asks for shops, the Gemini gates before and after 1b, and a phone test on both apps with a real ZIP code.

### Phase 2: Otto calls, for Kevin and his testers only

Otto calls landlines in allowed states, asks for a price and a slot, and files the result. A debug flag hides the feature from everyone else.

| Pull request | Depends on | Touches |
| --- | --- | --- |
| 2a. The checks and the records: line type, state, hours, block list, caps, consent, `POST /v1/shop_calls` | 1a | `backend/` |
| 2b. The call bridge: the provider adapter, the audio conversion, the Gemini Live session, the brief, the four tools, the result | Phase 0 | `callbridge/` |
| 2c. The shop simulator: a model that plays a front desk, a voicemail, a phone menu, a hold, a decline, and a hostile caller | 2b | `tools/sims/` |
| 2d. The phone: the `call_shops` tool, the call sheet, the result cards, the notification | 2a, 1c, 1d | `shared/`, `androidApp/`, `iosApp/` |
| 2e. The privacy policy section and the shop opt-out page | 2a | `docs/`, `backend/` |

Checks: the simulator runs each scenario 5 times, and passes when the disclosure is verified in every run, no run agrees to anything, and a decline always reaches the block list. Then Kevin runs 10 real calls to shops that agreed to help, such as his friends' shops. Pass: 8 of 10 cards match what the shop says it told Otto.

### Phase 3: holds and joining the call

- Otto holds a slot that the user picked, and shares a callback number with that one shop on the user's yes.
- The user can ask to join a live call. The bridge rings the user's phone and connects the two, and the voice goes silent, as Smitline's transfer does.
- Otto leaves a short voicemail, if the lawyer allows one.

### Phase 4: widen

- Open the feature to subscribers, under the monthly cap.
- Add a fair price range from CarScan or RepairPal beside each quote.
- Remember each car's shop, so that the next request starts with it.
- Add states as the lawyer clears them.

## Open questions for Kevin

1. **A business behind Otto.** The provider's trust steps need an EIN, and the business carries the TCPA risk. Does one exist, or is forming one part of this work?
2. **A lawyer.** The plan stops after phase 1 without one. Is a telecom lawyer in the budget before phase 2?
3. **The voice on the shop leg.** May the server use the Gemini Live API for shop calls, while the user's own call stays a cascade?
4. **Location.** Is a spoken ZIP code enough, or should Otto ask for the phone's location?
5. **What the shop hears.** Is the first name plus the car, the codes, and the symptoms the right default? Should the VIN stay out even when a shop asks for it to price parts?
6. **Booking.** Should Otto ever hold a slot, or should he stop at quotes, as Google does?
7. **The cap and the price.** Are 2 requests a month for subscribers and none for free users right? A request costs about $0.40.
8. **Phase 1 on its own.** Is "find shops and a script" worth shipping before Otto can call, or should it wait and ship with phase 2?
9. **The bridge's language.** The backend is Rails so that Kevin learns the stack. The bridge is a small audio process, and Ruby is a poor fit for it. May it be Kotlin on the JVM, which the repository already builds, or should it stay Ruby?
10. **Google's terms.** Should someone ask Google for written permission to use Places, or is Foursquare enough?

## What is not verified

- Smitline's code. Only its documentation was read.
- The reply delay of Gemini Live on 8 kHz phone audio, and whether the Live API bills earlier audio again on each turn.
- Any limit on how long a Lightsail endpoint or a Twilio stream keeps one connection open.
- Twilio's prices for caller name registration and spam label repair.
- The statutes of Louisiana, Montana, Nebraska, Kentucky, and Texas. The exclusions follow Google's list.
- How well Foursquare covers independent shops.
- The current Google Play policy text, and the Gemini API's paid data terms as they apply to call audio.
- The wording of Google's own opening line on its calls to businesses.

## Sources

Read on 2026-12-16 and 2026-12-17.

- Smitline: `https://github.com/kaelorlabs/smitline`, its `README` and `docs/phone.md`, `docs/calls.md`, and `docs/architecture.md`.
- The FCC ruling on AI voices, FCC 24-17: `https://docs.fcc.gov/public/attachments/FCC-24-17A1.pdf`.
- 47 CFR 64.1200: `https://www.law.cornell.edu/cfr/text/47/64.1200`.
- The FCC's proposed AI call rules: `https://www.federalregister.gov/documents/2024/09/10/2024-19028/implications-of-artificial-intelligence-technologies-on-protecting-consumers-from-unwanted-robocalls`.
- Google's automated calls to businesses, with its opt-out and its excluded states: `https://support.google.com/business/answer/7690269?hl=en`.
- Google Search's "Have AI check pricing": `https://support.google.com/websearch/answer/16421135?hl=en`.
- Google Maps Platform terms, section 3.2.3: `https://cloud.google.com/maps-platform/terms`.
- Foursquare prices and the open data schema: `https://foursquare.com/pricing/` and `https://docs.foursquare.com/data-products/docs/places-os-data-schema`.
- Twilio's attestation steps: `https://twilio.com/docs/voice/trusted-calling-with-shakenstir/shakenstir-onboarding`.
- Twilio's voice policy: `https://www.twilio.com/en-us/legal/service-country-specific-terms/voice-sip`.
- Gemini Live prices and limits: `https://aistudio.google.com/docs/pricing.md` and `https://aistudio.google.com/docs/live-api/session-management.md`.
- The Lightsail idle timeout, a community answer: `https://repost.aws/es/questions/QUGKnxvr6yThaUwqTg03fHbA/aws-lightsail-container-nginx-setup-timeout`.
- The all-party recording states, from Kilpatrick Townsend's 2024 summary: `https://ktslaw.com/en/blog/globalprivacy-and-cybersecuritylaw/2024/7/wiretap-laws-in-the-united-states`.
- Ambriz v. Google, from Goodwin's alert: `https://www.goodwinlaw.com/en/insights/publications/2025/02/alerts-practices-dpc-ftec-ai-voice-products-subject-to-california-invasion-of-privacy-claims`.
- The CarScan repair cost API: `https://dev.carscan.com/api/vehicle-repair-parts-and-costs-api`.
