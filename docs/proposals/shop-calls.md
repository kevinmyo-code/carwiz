# Proposal: Otto calls nearby shops for a quote

Kevin asked on 2026-12-17 for a plan to let Otto phone nearby mechanics for the user, after the example of Smitline. This page is that plan. Nothing here is built, and nothing here is decided. Kevin set the product shape on 2026-12-17, in two tiers, and [the next section](#how-the-user-sees-it) follows it. Every other pick is a recommendation for Kevin, and [the open questions](#open-questions-for-kevin) list the calls that only he can make.

This page is not legal advice. A lawyer must review [the legal rules](#legal-rules-the-design-follows) before any call reaches a shop that is not a tester.

## What changes

After Otto explains what is wrong, he can recommend repair shops near the user, each with a profile and a number to tap. That is tier 1. Otto then offers to phone the shops that the user picks. Otto's server calls each shop with an AI voice, which says that it is an AI assistant that calls for a named customer, describes the car, the codes, and the symptoms, and asks for a price and the soonest slot. Otto then sums up the answers and can book a slot. That is tier 2.

The feature fits Otto's positioning of 2026-12-17: Otto closes the loop. Today the loop ends at "a mechanic should look at this". With shop calls, the loop ends at a price and a slot.

## How the user sees it

> Ruling, 2026-12-17 (Kevin): the recommendation system has two tiers. In tier 1, Otto recommends nearby mechanics, from the phone's location while the app is in use, or from a place that Otto asks for by voice. Each shop gets a profile with reviews, price estimates, and a number that opens the phone's call screen. In tier 2, Otto asks whether the user wants him to call the shops. The user picks the shops by tapping their cards or by voice with a confirmation. Otto calls in the background while the user's call goes on, or after the user drops it. Afterward Otto gives a summary and a price estimate, or books a slot.

### Tier 1: Otto recommends nearby shops

1. **The ask.** The user asks in a call, or Otto offers once, in his own words, when a diagnosis ends with "a shop should look at this".
2. **Where.** When the user has allowed location while the app is in use, Otto uses it. Otherwise Otto asks by voice where the user is, and a ZIP code, a town, or a neighbourhood is enough. Otto asks for the permission at most once, at the first shop search, and a no never blocks the feature.
3. **The cards.** The call screen shows one card for each shop, and Otto says a line about each. A card is the shop's profile:
   - The name, the distance, and whether the shop is open now.
   - The rating, the number of reviews, and a few review lines.
   - A price estimate for the likely repair on this car in this area. The estimate comes from a published price source, not from the shop, and the card says so.
   - The number. A tap opens the phone's own call screen with the number filled in. Otto places no call in tier 1.
4. **A script.** One tap behind the number, the card shows what to tell the shop: the car, the codes, and the symptoms.

Tier 1 needs no telephony provider, no business registration, and no legal review of AI calls.

### Tier 2: Otto calls the shops that the user picks

1. **The offer.** After the cards, Otto asks whether the user wants him to call the shops instead.
2. **The pick.** The user taps the cards to pick shops, or names them by voice. After a pick by voice, Otto reads the names back and waits for a yes. Otto calls at most three shops for one request.
3. **The call sheet.** Before the yes, the screen shows the facts that Otto will share: the user's first name, the car's year, make, model, and mileage, the trouble codes, and the symptoms in the user's words. The screen says that Otto shares no VIN, no phone number, and no address. One yes covers that call sheet only. The consent, the call sheet, and the time are stored with the request.
4. **In the background.** Otto's server places the calls, so the user's call with Otto goes on. The user can also end the call or leave the app, and the shop calls still run. Each card shows its state: waiting, calling, or done.
5. **The answers.** When the last shop call ends, Otto gives a summary: the price or range that each shop said, the soonest slot, and how the price compares with the estimate. A user who is still in the call hears it at the next pause. A user who left gets a notification, and the summary opens with it. Each card keeps the transcript one tap behind, and says "A phone estimate, not a binding quote". A shop that did not answer, declined, or could not be called says so in plain words.
6. **Booking.** The user picks a shop and a slot, and agrees to share a callback number with that one shop. Otto calls back and books the slot. Otto never approves a repair, a fee, or a payment.

A shop that Otto cannot call keeps its tier 1 card, and the card says why in a few words. That covers a mobile number, an excluded state, and a shop on the block list.

Android and the iPhone get each tier together, under the parity rule.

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
phone ◀── result cards ────────────┴──── result ───────── telephony   Gemini
                                                           provider
                                                              │
                                                              ▼
                                                           the shop
```

- **Rails** keeps today's jobs and adds the shop call records. It finds the shops, runs every pre-call check, stores the consent, and serves the results. Rails holds the provider key and the lookup key, as it holds the Gemini key.
- **The call bridge** is a new, small process. For one call it holds the provider's media stream and the voice's connections to Gemini. It converts the audio between them, runs the brief, and posts the result to Rails.
- **The phone** gets a client in `shared/backend` and a tool that Otto can call. No audio from the shop call reaches the phone.

### Why the bridge is its own process

Lightsail container services probably can hold the socket. A community answer on AWS re:Post gives the public endpoint a 60 second idle timeout, and a media stream sends a frame every 20 ms. The backend already keeps speech-to-text sockets open through that endpoint with a ping every 5 seconds. No AWS page gives a maximum connection lifetime, and nobody has measured one.

The risks are elsewhere. A deploy of Rails replaces the containers and would cut every live call. The Micro container has a quarter of a shared CPU, and audio conversion would share it with the API. A $5 a month Lightsail instance for the bridge avoids both. A test before tier 2 measures a 10-minute call before this pick stands.

### The voice on the phone line

Two voice paths can talk to the shop. Kevin asked on 2026-12-17 why the shop leg should not use the same cascade as Otto's own calls. It can. Nothing in the design needs the Live API, and the bridge reaches the voice through one port, so either path fits.

| | The cascade on the server | Gemini Live on the server |
| --- | --- | --- |
| What it is | Speech-to-text, the text model, and text-to-speech, as in Otto's own calls. | One speech-to-speech session. |
| Reply delay | Otto's phone measured a median of 1.5 to 2.3 s from the last word to first audio on 2026-12-17. On the server, the relay hop goes away, which was about 300 ms on the model and 180 ms on speech. An estimate, not a measurement: 1.1 to 1.6 s. | Not measured on phone audio. The vendor's material puts speech-to-speech replies well under a second. |
| Phone audio | Speech-to-text and the turn detector were tuned on a phone's wideband microphone. A phone line is 8 kHz, with a stranger, hold music, and a noisy shop. Not tested. | The 4 Live model card names telephony voice detection. Not tested. |
| Barge-in | Otto's own turn logic does it, with its echo tail and its end-of-turn rules. A false end of turn is an open bug, #398. | The model does it. |
| Reuse | The same models, prompt style, tool calling, gates, and call simulations as Otto. The shop hears Otto's own voice. The turn logic lives in `shared/voice`, which builds for Android and the iPhone only, so the bridge needs a JVM target for that module or a port of it. | A second voice stack with its own prompt, its own tests, and its own failure modes. Less code in the bridge. |
| Cost of the voice for a 3-minute call | About $0.05, and about $0.07 from 2027-01-01, when the text-to-speech price doubles. | About $0.04. |
| The 2026-12-11 ruling | Follows it. | Needs Kevin to allow the Live API for the shop leg. |

The reply delay decides this. A front desk that hears more than about a second and a half of silence says "hello?" or hangs up. Otto covers his own delay with a pre-recorded filler, and the shop leg can do the same.

This plan now recommends the cascade first, because it keeps one voice stack and Kevin's ruling. The ten test calls before tier 2 run both paths on a real phone line. The cascade stays when its median delay is under 1.5 s and it handles an interruption in 9 of 10 tries. Otherwise the plan asks Kevin to allow Gemini Live for the shop leg.

For the cascade, the bridge decodes the provider's 8 kHz mu-law audio and streams it to speech-to-text as PCM, and it reduces the 24 kHz speech output to 8 kHz. Gemini Live needs the same two conversions.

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
- What the voice may agree to: nothing on a quote call. On a booking call, one named slot.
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
| Google Places API | $35 at the tier with phone, hours, and rating, 1,000 free a month | All three | Section 3.2.3 bars use with text-to-speech, bars a product "substantially similar to" a Google feature, and bars storing anything but a place id. Google Search already phones auto shops for prices. |
| Yelp Places API | $7.99 to $14.99, by 2024 prices | All three | Caching for 24 hours only, and no "analysis". |
| OpenStreetMap | Free | Patchy | The public servers ban commercial apps. |

This plan recommends Foursquare: the open data as a server-side table of US repair shops, and the Places API for fresh numbers and hours on the shops that Otto is about to call. Google's terms rule Google out as the record that Otto speaks and calls. Google can still supply the reviews that a card shows, as the next section says.

Nobody has measured how well Foursquare covers independent mechanics. A test before tier 1 checks 20 shops near Kevin against it.

### Reviews on the card

Kevin asked on 2026-12-17 whether the cards can show Google or Yelp reviews. They can show them. Otto cannot say them. The terms below were read on 2026-12-17.

| Source | What a card may show | What the terms bar | Price |
| --- | --- | --- | --- |
| Google Places | The rating, the review count, up to 5 reviews, and Google's own review summary. No map is needed. The card must show the Google Maps logo, credit each review's author, link each review to Google Maps, and show Google's disclosure text under a summary. | Section 3.2.3(a)(iv) bars use "with text-to-speech services", so Otto may not speak a rating, a review, or any other Places content. Otto may not store anything but the place id, so each card fetches fresh. Section 3.2.3(d) bars a product "substantially similar" to a Google feature, and bars use "in a listings or directory service". | About $35 for 1,000 place lookups at the tier with reviews, and 1,000 free a month. The exact tier for reviews is not checked. |
| Yelp Places | The rating, the review count, and three excerpts of about 160 characters each. Yelp picks the excerpts. No full reviews. | Caching past 24 hours, and "analysis" of the data. The trial of 5,000 calls in 30 days is not for a shipped app. Yelp's terms on AI and on speech were not found. | A paid plan with 30,000 calls a month. The price is on the sign-up page only. Reported at $7.99 to $14.99 for 1,000 calls in 2024. |
| Foursquare | The rating, and short tips from users. | Nothing that affects this use was found. | $18.75 for 1,000 at the Premium tier. |
| RepairPal, Openbay, Carfax | Their own shop ratings, for shops in their networks. | By partner agreement only. No public API was found. | Not published. |

This plan recommends two sources, each with one job.

- **Foursquare is the record that Otto speaks and calls.** The name, the number, and the hours come from it. Otto may say them aloud, pass them to the model, and store them.
- **Google is what the card shows.** The rating, the reviews, and the review summary appear on the card, with Google's logo and links. They go from Google to the screen. Otto does not speak them, and the server does not store them.

When the user cannot look at the screen, Otto says the shop's name, the distance, the price estimate, and Foursquare's rating, and says that the reviews are on the screen.

Two risks stay with a lawyer or with Google. Tier 2 phones shops as Google Search does, so section 3.2.3(d) could bar any Google content in the same feature. A list of recommended shops could also count as "a listings or directory service". If either reading holds, the cards fall back to Yelp's excerpts or to Foursquare alone.

Tier 1's price estimate needs a price source. The CarScan repair cost API takes a VIN and a trouble code and returns a likely repair and its cost, so Otto could give a fair range before any call. RepairPal runs a partner program with a list of certified shops. Neither was tested.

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

### What a provider account needs, and what works without a business

Kevin has no registered business, as of 2026-12-17. Tier 1 needs none. For tier 2, these are the facts, read on 2026-12-17.

- Twilio offers an individual profile "if you're a sole proprietor or individual user exploring and building". The profile page lists "Unbranded voice calls" for it, and "Branded voice calls" only for a business profile.
- Every provider signs calls at the lowest attestation level, C, until the account is vetted. Twilio's full attestation needs an approved profile, a trust product, and a number bought on Twilio. Twilio's pages do not say whether an individual profile can reach full attestation. Not verified.
- Twilio's spam label repair, Voice Integrity, needs a business profile with an EIN or a DUNS number. Branded caller ID needs an EIN.

So an individual account can place the calls. The risk is how they arrive: a low attestation level and no way to repair a "Spam Likely" label. That risk is small for a handful of calls to shops that expect them, and large for calls to strangers.

| Stage | Without a business | With a business and an EIN |
| --- | --- | --- |
| Tier 1 | Works. | Works. |
| The tests before tier 2, to Kevin's own phone | Works. | Works. |
| Tier 2 for testers, to shops that agreed | Works, on an individual account. Calls may show as unverified. | Works. |
| Tier 2 for the public, to strangers | Not recommended. No label repair, and Kevin carries the TCPA risk in person, at $500 to $1,500 a call. | The plan's target. |

From general knowledge, not checked: the IRS issues an EIN to a sole proprietor for free, and an LLC is what separates Kevin's own assets from Otto's risk. A lawyer or an accountant should confirm both. The business question also touches the store accounts and the trademark search, which are already open decisions.

## Costs

The arithmetic assumes a 3-minute call, in which the shop's audio streams for 3 minutes and Otto speaks for 1.5 minutes.

| Item | Cost |
| --- | --- |
| Twilio: 3 minutes out, 3 minutes of stream, one detection, one line-type lookup | $0.071 |
| The voice: the cascade at about $0.05, or Gemini Live at $0.042 | $0.04 to $0.05 |
| One call | About $0.12 |
| One request to three shops, with the place lookups | About $0.40 |
| Fixed, each month: one number and the bridge instance | About $6 |

The cascade's line rises to about $0.07 on 2027-01-01. One unknown could raise the Gemini Live line: whether the Live API bills the session's earlier audio again on each turn. A test before tier 2 reads the real bill for ten test calls.

A request costs about 13% of a $3 monthly subscription, so the feature needs a cap. This plan proposes 2 requests a month for a subscriber and none on the free allowance, until Kevin sets prices.

## Legal rules the design follows

The research read the FCC's ruling, 47 CFR 64.1200, and the state statutes named below on 2026-12-16 and 2026-12-17. Law-firm summaries fill the rest. The list says what the design does, and a lawyer confirms or changes each line.

1. **Every call is an artificial voice call.** The FCC ruled in February 2024, in FCC 24-17, that an AI voice is an "artificial or prerecorded voice" under the TCPA. Damages are $500 a call, or $1,500 when willful.
2. **Otto calls landlines and fixed VoIP lines only.** The TCPA's consent rule covers every mobile number, even one that a shop lists as its business line. Rails checks the line type before every call. A mobile number keeps its tier 1 card, so that the user can call.
3. **Otto says who he is at the start.** The identification rule in 64.1200(b) covers all artificial voice messages, not only sales calls. The opening names Otto, the customer, and the purpose, says that the caller is an AI, and says that the call is transcribed. The voice gives a callback number when asked and at the close.
4. **Otto never pitches.** A request for a price is not telemarketing under the FCC's or the FTC's definitions. A pitch could make it telemarketing, so the brief bans one. A future referral fee from shops would need a new legal review.
5. **Otto calls only shops in allowed states.** The list goes by the shop's state. Indiana and Minnesota require consent or a live operator before any synthesized voice call. Google excludes those two and Louisiana, Montana, and Nebraska from its own calls to businesses, so Otto starts with the same five excluded. California's rule on automated calls may or may not cover a live AI agent, so California waits for the lawyer.
6. **Otto keeps no audio and says that the call is transcribed.** Thirteen states require every party's consent to a recording: California, Connecticut, Delaware, Florida, Illinois, Maryland, Massachusetts, Montana, Nevada, New Hampshire, Oregon, Pennsylvania, and Washington. California applies its rule to calls into California. Whether a live transcript counts as a recording is not settled, so the opening always says it. Keeping no audio matches Kevin's ruling of 2026-12-12 for Otto's own calls.
7. **Otto calls inside the shop's listed hours, and never before 9 a.m. or after 8 p.m. in the shop's time.** When the hours are unknown, Otto calls on weekdays from 9 a.m. to 5 p.m.
8. **Otto calls from his own number.** The number is bought from the provider and registered to Otto's business, and it is never the user's number. A person who calls it back hears who Otto is and how to stop the calls.
9. **One block list covers all users.** A shop that says "stop calling" in any words goes on the list during the call, and Rails checks the list before every call. Otto also publishes a web form and an email address for shops.
10. **The voice cannot commit the user.** It gets a price and, on a booking call, a slot that the user picked. It never approves work, a fee, or a payment.
11. **The card reports an estimate.** It quotes the shop's words and says "A phone estimate, not a binding quote".
12. **The shop hears only what the call sheet showed.** The user's yes is the permission that Apple's guideline 5.1.2 asks for before personal data goes to a third party. The privacy policy gets a new section, and the Play Data safety form and the App Store label name the shop as a recipient.
13. **The voice vendor may not use call audio for itself.** California privacy cases against AI call tools, such as Ambriz v. Google in 2025, turn on whether the vendor can use the call data. The Gemini API's paid terms must be read for this before launch.

The FCC proposed AI-specific disclosure rules in 2024. They are still a proposal, and the FCC's August 2026 agenda lists the next step as "undetermined".

### Limits against misuse

- Otto calls only numbers from the lookup source, in a car repair category. A user cannot type a number for Otto to call.
- A request holds at most 3 shops, each picked by the user. A user gets 1 request for each car each day.
- A shop gets at most 1 call from one user in 7 days, and at most 2 calls from Otto in a day across all users.
- A call ends after 6 minutes, or after 2 minutes on hold.
- Otto leaves no voicemail. He hangs up and reports "no answer".
- Otto calls no shop twice for the same request, and never calls back after a decline.

### What a lawyer must decide

1. Whether a call to a business landline needs no consent.
2. Whether California's rule on automated calls covers a live AI agent.
3. The list of allowed states, and whether Kentucky and Texas belong on it. Google excluded both in 2019.
4. Whether a live transcript is a recording in California, and the exact opening words.
5. Whether a booking that Otto makes binds the user.
6. The privacy policy section and the store disclosures.

## Build order

The order follows Kevin's two tiers. Each step ends at something that Kevin can try, and a later step starts only on his go.

### Tier 1

Tier 1 has two questions that a test settles first.

- [ ] Foursquare returns 16 or more of 20 real repair shops near Kevin, with the right number, and each one matches a Google place with reviews.
- [ ] The price source returns a believable range for 5 codes on Kevin's F-150 and Outlander. CarScan's repair cost API is the first candidate, and RepairPal's partner program is the second. Neither is tested.

| Pull request | Depends on | Touches |
| --- | --- | --- |
| 1a. The lookup: the shops table, the Foursquare adapter, the Google reviews adapter, the price adapter, `POST /v1/shop_search` | The two tests | `backend/` |
| 1b. The types, the `ShopSearch` port, the `find_shops` tool, and the backend client | 1a | `shared/model`, `shared/voice`, `shared/backend` |
| 1c. Android: the location ask, the shop cards in the call screen, tap to dial, the script | 1b, and the UI spec | `androidApp/` |
| 1d. iPhone: the same | 1b, and the UI spec | `iosApp/`, `shared/ios` |
| 1e. The privacy policy: location, and the lookup and price vendors | 1a | `docs/` |

Location needs care. The app asks for approximate location while in use only, and never in the background. The phone sends the location with the search and the server does not store it. Turn records hold no location today, and that stays true. The permission is new on both apps, so the privacy policy, the Play Data safety form, and the App Store label change.

Checks: unit tests against a fake lookup, a call simulation in `tools/sims` in which the user asks for shops with and without location, the Gemini gates 5 times before and after 1b, and a phone test on both apps.

### Tier 2

Tier 2 for the public waits for a business with an EIN and for the lawyer's answers. Tier 2 for testers, to shops that agreed, can run on an individual account. These tests come first, and no user sees them.

- [ ] A bridge prototype on a $5 Lightsail instance holds a 10-minute call to Kevin's own phone with no drop.
- [ ] Ten test calls to Kevin's phone, with Kevin as the shop, on Gemini Live and on the cascade. Each call measures the delay from the end of Kevin's words to Otto's first audio. The cascade passes at a median under 1.5 s and 9 of 10 interruptions handled. The real bill for the ten calls is within 30% of $0.12 a call.
- [ ] The line-type lookup labels 10 known mobile numbers and 10 known landlines correctly.

| Pull request | Depends on | Touches |
| --- | --- | --- |
| 2a. The checks and the records: line type, state, hours, block list, caps, consent, `POST /v1/shop_calls` | 1a | `backend/` |
| 2b. The call bridge: the provider adapter, the audio conversion, the voice port and its cascade adapter, the brief, the four tools, the result | The tests | `callbridge/` |
| 2c. The shop simulator: a model that plays a front desk, a voicemail, a phone menu, a hold, a decline, and a hostile caller | 2b | `tools/sims/` |
| 2d. The phone: the offer, the pick by tap or by voice, the call sheet, the card states, the summary in the call, the notification | 2a, 1c, 1d | `shared/`, `androidApp/`, `iosApp/` |
| 2e. The privacy policy section and the shop opt-out page | 2a | `docs/`, `backend/` |
| 2f. Booking: the callback number consent and the booking call | 2d | `backend/`, `callbridge/`, `shared/`, both apps |

Otto's own call and the shop calls run at once, so 2d adds a new kind of turn: a result that arrives while the user talks. Otto holds the summary until the user stops speaking, as he holds a driving alert in a call today.

Tier 2 opens to Kevin and his testers first, behind a debug flag, and to subscribers after the checks pass.

Checks: the simulator runs each scenario 5 times, and passes when the disclosure is verified in every run, no run agrees to anything outside its brief, and a decline always reaches the block list. Then Kevin runs 10 real calls to shops that agreed to help, such as his friends' shops. Pass: 8 of 10 summaries match what the shop says it told Otto.

### Later

- The user can ask to join a live shop call. The bridge rings the user's phone and connects the two, and the voice goes silent, as Smitline's transfer does.
- Otto leaves a short voicemail, if the lawyer allows one.
- Otto remembers each car's shop, so that the next search starts with it.
- More states, as the lawyer clears them.

## Open questions for Kevin

Kevin's ruling of 2026-12-17 settled four earlier questions: tier 1 ships on its own, location comes from the permission or from a spoken place, Otto may book, and the user picks the shops.

1. **A business behind Otto.** Kevin has none today. Tier 1 and tester calls work without one. Will Kevin form one before tier 2 opens to the public?
2. **A lawyer.** Tier 2 cannot reach a stranger's shop without one. Is a telecom lawyer in the budget?
3. **The voice on the shop leg.** The plan starts with the cascade. If the phone-line test fails it, may the server use the Gemini Live API for shop calls only? Kevin answered on 2026-12-17: shop calls try speech to speech on Gemini Live, and Otto's own calls stay on the cascade. See [the Live bench](../recommendations/live-vs-cascade.md).
4. **Reviews.** The plan shows Google's reviews on the card and has Otto speak only Foursquare's facts. Is a card that shows more than Otto says acceptable? The other choice is Yelp's three short excerpts.
5. **The price estimate's source.** Is a third-party estimate acceptable on the card when it is labelled as one? Otto's own model could also guess a range, which costs nothing and is less reliable.
6. **What the shop hears.** Is the first name plus the car, the codes, and the symptoms the right default? Should the VIN stay out even when a shop asks for it to price parts?
7. **The cap and the price.** Are 2 calling requests a month for subscribers and none for free users right? A request costs about $0.40. Tier 1 costs about 2 to 4 cents a search, so it needs no cap beyond the turn limit.
8. **The bridge's language.** The backend is Rails so that Kevin learns the stack. The bridge is a small audio process, and Ruby is a poor fit for it. May it be Kotlin on the JVM, which the repository already builds, or should it stay Ruby?

## What is not verified

- Smitline's code. Only its documentation was read.
- The reply delay of the cascade and of Gemini Live on 8 kHz phone audio, and whether the Live API bills earlier audio again on each turn.
- Any limit on how long a Lightsail endpoint or a Twilio stream keeps one connection open.
- Twilio's prices for caller name registration and spam label repair, and the attestation level that an individual Twilio profile can reach.
- The statutes of Louisiana, Montana, Nebraska, Kentucky, and Texas. The exclusions follow Google's list.
- How well Foursquare covers independent shops, and how often a Foursquare shop matches a Google place.
- Yelp's current price, and Yelp's terms on AI and on speech.
- Which Google price tier returns reviews.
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
- Google Maps Platform terms, section 3.2.3, last modified 2026-08-26: `https://cloud.google.com/maps-platform/terms`.
- Google's Places display rules: `https://developers.google.com/maps/documentation/places/web-service/policies`.
- Yelp's Places API limits: `https://docs.developer.yelp.com/docs/places-faq`.
- Foursquare prices and the open data schema: `https://foursquare.com/pricing/` and `https://docs.foursquare.com/data-products/docs/places-os-data-schema`.
- Twilio's attestation steps: `https://twilio.com/docs/voice/trusted-calling-with-shakenstir/shakenstir-onboarding`.
- Twilio's individual and business profiles: `https://www.twilio.com/docs/trust-hub/profiles`.
- Twilio's voice policy: `https://www.twilio.com/en-us/legal/service-country-specific-terms/voice-sip`.
- Gemini Live prices and limits: `https://aistudio.google.com/docs/pricing.md` and `https://aistudio.google.com/docs/live-api/session-management.md`.
- The Lightsail idle timeout, a community answer: `https://repost.aws/es/questions/QUGKnxvr6yThaUwqTg03fHbA/aws-lightsail-container-nginx-setup-timeout`.
- The all-party recording states, from Kilpatrick Townsend's 2024 summary: `https://ktslaw.com/en/blog/globalprivacy-and-cybersecuritylaw/2024/7/wiretap-laws-in-the-united-states`.
- Ambriz v. Google, from Goodwin's alert: `https://www.goodwinlaw.com/en/insights/publications/2025/02/alerts-practices-dpc-ftec-ai-voice-products-subject-to-california-invasion-of-privacy-claims`.
- The CarScan repair cost API: `https://dev.carscan.com/api/vehicle-repair-parts-and-costs-api`.
