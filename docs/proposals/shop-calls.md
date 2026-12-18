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
5. **The answers.** When the last shop call ends, Otto gives a summary, and the transcript is one tap behind. [A later step lets the user listen in and take over](#seeing-and-hearing-a-shop-call). The summary says the price or range that each shop said, the soonest slot, and how the price compares with the estimate. A user who is still in the call hears it at the next pause. A user who left gets a notification, and the summary opens with it. Each card keeps the transcript one tap behind, and says "A phone estimate, not a binding quote". A shop that did not answer, declined, or could not be called says so in plain words.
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
- Smitline runs on OpenAI's speech-to-speech model. Otto uses his own cascade.

## Architecture

### Where the call runs

The phone never places the shop call. The server does, so the call does not depend on the phone's signal, the user's number is never shown, and one process can enforce every limit.

```
phone ── POST /v1/shop_calls ──▶ Rails ── checks, then a job ──▶ call bridge
                                   ▲                              │      │
                                   │                              ▼      ▼
phone ◀── result cards ────────────┴──── result ───────── telephony   the voice
                                                           provider
                                                              │
                                                              ▼
                                                           the shop
```

- **Rails** keeps today's jobs and adds the shop call records. It finds the shops, runs every pre-call check, stores the consent, and serves the results. Rails holds the provider key and the lookup key, as it holds the Gemini key.
- **The call bridge** is a new, small process. For one call it holds Twilio's media stream and the cascade's connections for speech-to-text, the model, and text-to-speech. It converts the audio between them, runs the brief, and posts the result to Rails.
- **The phone** gets a client in `shared/backend` and a tool that Otto can call. No audio from the shop call reaches the phone in the beta.

### Why the bridge is its own process

Lightsail container services probably can hold the socket. A community answer on AWS re:Post gives the public endpoint a 60 second idle timeout, and a media stream sends a frame every 20 ms. The backend already keeps speech-to-text sockets open through that endpoint with a ping every 5 seconds. No AWS page gives a maximum connection lifetime, and nobody has measured one.

The risks are elsewhere. A deploy of Rails replaces the containers and would cut every live call. The Micro container has a quarter of a shared CPU, and audio conversion would share it with the API. A $5 a month Lightsail instance for the bridge avoids both. A test before tier 2 measures a 10-minute call before this pick stands.

### The voice on the phone line

Two voice paths can talk to the shop. Kevin asked on 2026-12-17 why the shop leg should not use the same cascade as Otto's own calls. It can. The bridge reaches the voice through one port, so either path fits. The table is the comparison that Kevin ruled on.

| | The cascade on the server | Gemini Live on the server |
| --- | --- | --- |
| What it is | Speech-to-text, the text model, and text-to-speech, as in Otto's own calls. | One speech-to-speech session. |
| Reply delay | Otto's phone measured a median of 1.5 to 2.3 s from the last word to first audio on 2026-12-17. On the server, the relay hop goes away, which was about 300 ms on the model and 180 ms on speech. An estimate, not a measurement: 1.1 to 1.6 s. | Not measured on phone audio. The vendor's material puts speech-to-speech replies well under a second. |
| Phone audio | Speech-to-text and the turn detector were tuned on a phone's wideband microphone. A phone line is 8 kHz, with a stranger, hold music, and a noisy shop. Not tested. | The 4 Live model card names telephony voice detection. Not tested. |
| Barge-in | Otto's own turn logic does it, with its echo tail and its end-of-turn rules. A false end of turn is an open bug, #398. | The model does it. |
| Reuse | The same models, prompt style, tool calling, gates, and call simulations as Otto. The shop hears Otto's own voice. The turn logic lives in `shared/voice`, which builds for Android and the iPhone only, so the bridge needs a JVM target for that module or a port of it. | A second voice stack with its own prompt, its own tests, and its own failure modes. Less code in the bridge. |
| Cost of the voice for a 3-minute call | About $0.05, and about $0.07 from 2027-01-01, when the text-to-speech price doubles. | About $0.04. |
| The 2026-12-11 ruling | Follows it. | Needs Kevin to allow the Live API for the shop leg. |

> Ruling, 2026-12-17 (Kevin): shop calls try speech to speech, on Gemini Live. Otto's own calls stay on the cascade.

[The Live bench](../recommendations/live-vs-cascade.md) of 2026-12-17 measured both paths on a simulated phone line. The median time to first audio was 563 ms on Live and 1,169 ms on the cascade, and the slowest of 24 turns was 1,167 ms on Live and 1,568 ms on the cascade. The estimates in the table above came before the bench. That speed was the reason for the 2026-12-17 ruling.

> Ruling, 2026-12-18 (Kevin): shop calls stay on the same cascade as Otto's own calls, because Otto is moving off Gemini. This replaces the Gemini Live ruling of 2026-12-17.

The cascade that Otto is moving to is Cartesia speech-to-text and text-to-speech, with a Gemma model on Amazon Bedrock between them. That stack is named here as the project planned it on 2026-12-18. This repository does not record the move yet, and nothing on this page measured it. The table and the bench above describe the Gemini cascade and Gemini Live, so they stay as history.

#### What the cascade means for the shop leg

- **One voice stack.** The shop leg uses the same speech and model vendors, the same prompt style, and the same gates and simulations as Otto's own calls. The shop hears Otto's own voice.
- **Code sees each sentence first.** The model's reply is text before it is speech. So the bridge can check a reply against the brief before the shop hears it, which a speech-to-speech model does not allow.
- **A transcript comes for free.** Speech-to-text already produces the shop's words, and the model produces Otto's. The cards and the checks use them.
- **Otto's turn logic must run on the server.** The turn detector, the echo tail, and the interruption rules live in `shared/voice`, which builds for Android and the iPhone only. The bridge needs a JVM target for that module, or a port of it. Its tuning comes from a phone's wideband microphone, and a phone line is 8 kHz, with a stranger, hold music, and a noisy shop.
- **The target is 0.8 s, as for every voice turn.**

	> Ruling, 2026-12-18 (Kevin): a shop call turn must come in under 0.8 seconds, the same target as any other voice turn.

	This plan measures the target as Otto's own turn gate does: from the other person's last word to the first word of the real answer. The acknowledging clip does not count as the answer.
- **The reply delay is the risk.** On the simulated phone line, the Gemini cascade took a median of 1,169 ms to first audio, against 563 ms for Gemini Live. A front desk that hears more than about a second of silence says "hello?" or hangs up. That Gemini cascade misses 0.8 s by about 370 ms, so the new stack must be that much faster on a phone line. Nobody has measured it there. The short recorded clip that acknowledges a turn on Otto's own calls can cover the wait on the shop leg too.
- **The same four tools.** The model calls the tools below as it calls Otto's tools today. They act on the call itself, and none fetches data. Everything that the user agreed to goes into the brief before the call.

The bridge decodes the provider's 8 kHz mu-law audio and streams it to speech-to-text as PCM. It reduces the speech output to 8 kHz and encodes it. Cartesia's audio formats for phone lines were not checked.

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

### Seeing and hearing a shop call

> Ruling, 2026-12-17 (Kevin): the user gets both. After each shop call, a summary and the full transcript, as text with no stored audio. That ships with the beta. During a call, a live listen-in with a button to take over. That is the next step after the beta.

#### After the call, in the beta

- Each card holds Otto's summary, and the whole transcript one tap behind it, with each line marked as Otto's or the shop's.
- The transcript is the proof. The price on the card is a quote from it, and the user can read what Otto said in their name.
- Otto keeps no audio. The transcript follows the rules for Otto's own calls: it stays out of backup, the user can delete it, and it is deleted after 1 year.
- The opening line already says that the call is transcribed, so the beta adds no new disclosure.

#### During the call, after the beta

- **Live text first.** The card shows the transcript as the call runs. This needs no new audio path and no new disclosure, so it is the first pull request of this step.
- **Listen in.** The user taps **Listen** and hears both sides. The user's microphone stays off. Otto's own call with the user goes on hold while the user listens, under the hold rule of 2026-12-13.
- **Take over.** The user taps **Take over**. The voice says one line, such as "Kevin is joining the call now", and goes silent. The user then talks to the shop, and the voice does not come back. The transcript keeps running, so the card stays complete.
- **When Otto asks for help.** When a shop asks something outside the brief, the voice can say "let me check with Kevin", and the user gets a notification with **Take over**. If the user does not join within a minute, the voice says that the customer will call back, and ends the call.

#### Consent and disclosure

- A silent listener is the problem case. Smitline keeps its own listen-in off by default because the other party is not told. In the states where every party must consent, listening in can count as eavesdropping even when nothing is stored. So the opening line gains a few words once this step ships, such as "Kevin may listen or join". A lawyer settles the wording.
- Listening in stores nothing. Otto still keeps no audio.
- After a takeover, a person is speaking, so the call is no longer an artificial voice call from that point. The opening already covered the AI part. The transcript goes on, which the opening also covered.
- The user's number is not shown to the shop in either mode. The call still comes from Otto's number.

#### How the audio reaches the user

Two ways exist, and a prototype picks one before the build.

| | A Twilio conference that rings the user's phone | Audio inside the app, through the call bridge |
| --- | --- | --- |
| How it works | The shop leg and the voice sit in a Twilio conference. Twilio calls the user's phone, muted for listening and unmuted for a takeover. | The bridge already holds the shop's audio. It streams that audio to the app, and takes the user's microphone for a takeover. |
| App work | Small. The phone's own call screen does the audio. | Larger. Both apps need a second audio path beside Otto's own call. |
| What Otto needs | The user's phone number. | Nothing new. |
| Added cost for a 3-minute call | One more outbound leg at $0.014 a minute, about $0.04, plus Twilio's conference fee, which was not checked. | None from Twilio. |
| Fit with Otto's call | The incoming phone call puts Otto on hold, which the hold rule already handles. | Otto's call must mute itself. |

This plan leans to the conference for the first build, because the app work is small and Smitline's takeover works the same way. Either way, pull request 2b keeps the shop leg separate from the voice, so that a listener can join without a change to the shop leg.

### Where the code goes

| Part | Place |
| --- | --- |
| The request, the brief, and the result types | `shared/model` |
| A `ShopCalls` port that Otto's tool uses, and the tool itself | `shared/voice` |
| The backend client behind the `Http` port | `shared/backend` |
| The call sheet and the result cards | `androidApp` and `iosApp`, after a spec in `design/switchboard.md` that Kevin approves |
| The endpoints, the checks, the block list, and the records | `backend/` |
| The call bridge | A new folder, `callbridge/`, with its own build and CI job |
| The provider and the lookup source | One adapter each, behind a port, so that a vendor change touches one file |

A new tool declaration moves unrelated model gates, as the 2026-12-16 gate runs showed. The pull request that adds Otto's `call_shops` tool runs every gate 5 times before and after.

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

### A personal Twilio account

> Ruling, 2026-12-17 (Kevin): the shop calls run on a personal Twilio account, with no registered business for now, for a beta with friends and then a public trial.

These facts were read on 2026-12-17.

- Twilio offers an individual profile "if you're a sole proprietor or individual user exploring and building". The profile page lists "Unbranded voice calls" for it, and "Branded voice calls" only for a business profile.
- Every provider signs calls at the lowest attestation level, C, until the account is vetted. Twilio's full attestation needs an approved profile, a trust product, and a number bought on Twilio. Twilio's pages do not say whether an individual profile can reach full attestation. Not verified.
- Twilio's spam label repair, Voice Integrity, needs a business profile with an EIN or a DUNS number. Branded caller ID needs an EIN.

So a personal account can place the calls. Two risks come with it, and Kevin accepted them for the beta and the trial.

- **How the calls arrive.** A shop may see an unverified caller or "Spam Likely", and a personal account cannot repair that label. The trial should record how many shops answer, so that the answer rate shows the cost.
- **Who carries the risk.** With no business, Kevin carries the TCPA risk in person, at $500 to $1,500 a call. The design's own limits matter more for that reason: landlines only, the allowed states, the opening line, the block list, and the caps all stay.

From general knowledge, not checked: the IRS issues an EIN to a sole proprietor for free, and an LLC is what separates Kevin's own assets from Otto's risk. Both can come later without a change to the code, because the number can move to a business profile.

#### What Kevin sets up

Only Kevin can do these steps, because they need his identity and his card. The steps come from Twilio's documentation and from general knowledge of its console. Nobody walked through them for this plan, so a menu name may differ.

1. Sign up at `https://www.twilio.com/try-twilio` with your own email. Verify the email and your mobile number.
2. Upgrade the account from the trial, under **Billing**, and add $20. A trial account calls only numbers that you verified, and it plays a trial message first.
3. In **Trust Hub**, create an individual profile. Use your legal name and home address.
4. Buy one US local number with voice, in your own area code, under **Phone Numbers**. It costs about $1.15 a month.
5. In **Trust Hub**, look for **SHAKEN/STIR** and try to assign the profile and the number. Note what the console says, because Twilio's pages do not say whether an individual profile qualifies.
6. In **Trust Hub**, try to register the caller name `OTTO` for the number, under **CNAM**. Note what the console says.
7. Under **Voice**, then **Settings**, then **Geo permissions**, leave only the United States on.
8. Under **Billing**, set a usage trigger that emails you at $20 in a month.
9. Under **Account**, then **API keys & tokens**, create a standard API key. The page shows its secret once.
10. Set the three secrets yourself, so that none passes through a chat:

	```
	gh secret set TWILIO_API_KEY_SID --repo kevinmyo-code/carwiz
	gh secret set TWILIO_API_KEY_SECRET --repo kevinmyo-code/carwiz
	gh secret set TWILIO_AUTH_TOKEN --repo kevinmyo-code/carwiz
	```

	`gh secret set` asks for the value, so it stays out of the shell history. The deploy workflow passes the secrets to the backend, as it does for `GEMINI_API_KEY`.

Then tell the agent these values in chat. None is a secret, and none goes into the repository.

- The Account SID, which starts with `AC`.
- The number that you bought.
- Whether the individual profile was approved, and what steps 5 and 6 showed.

Never paste the auth token or the API key secret into a chat.

### What a shop sees when many users' Ottos call

Kevin asked on 2026-12-17 whether a shop would see the same number call many times, when several users ask Otto to call it. It would, and the plan wants that.

- **One number, with a name.** Every shop call comes from the one number that Kevin buys. A shop that sees the same number each time can learn it, save it, call it back, or block it. Twilio registers a caller name, CNAM, for free, and the name "can appear on customers' landlines and mobile phones for US local numbers". The name would be "OTTO". Twilio's page asks for a compliance profile and does not say whether an individual profile qualifies. Not verified.
- **No number cycling.** Otto never rotates through numbers to look new. Rotation is what spam callers do, it defeats a shop's block, and it would defeat Otto's own block list in the shop's eyes.
- **A cap for each shop.** A shop gets at most 2 calls from Otto in a day across all users, and at most 1 from the same user in 7 days. When a shop is at its cap, the user keeps the tier 1 card and calls the shop directly. The trial should watch how often the cap is hit before anyone raises it.
- **One opening line.** Each call opens the same way and names its customer, so a front desk learns within a few calls what an Otto call is.
- **The block list.** A shop that says "stop calling" gets no more calls from any user's Otto. The number's voicemail greeting and Otto's website say how to opt out.
- **Local numbers later.** When Otto has users in several regions, each region gets one fixed local number, because shops answer a local area code more often. That is one number for each region, kept for good, and not a pool.

#### The user's own number as caller ID

Twilio can show a number that it does not own as the caller ID, after the number's owner verifies it by a code. From general knowledge, not checked: a verified caller ID costs nothing, and a personal account can add one. Twilio signs a call at level B when it "knows the customer" and not the customer's right to the number, so such a call would get B at best.

This plan does not recommend it for quote calls.

- The shop's callback would ring the user, and not Otto, so Otto could not explain the call or take an opt-out.
- The quote call shares no phone number today, and the user's number would go to every shop that Otto tries.
- Each user would need a verification step, which the product brief's "it just works" rule argues against.
- A shop would see a new number on every call, so it could not learn or block Otto.

A booking call already shares the user's callback number with one shop, by voice and with consent. That covers the case in which a shop must reach the user.

## Costs

The arithmetic assumes a 3-minute call, in which the shop's audio streams for 3 minutes and Otto speaks for 1.5 minutes.

| Item | Cost |
| --- | --- |
| Twilio: 3 minutes out, 3 minutes of stream, one detection, one line-type lookup | $0.071 |
| The voice: speech-to-text, the model, and text-to-speech on the new cascade | Not priced yet. The Gemini cascade was about $0.05. |
| One call | About $0.12, until the new cascade is priced |
| One request to three shops, with the place lookups | About $0.40 |
| Fixed, each month: one number and the bridge instance | About $6 |

A test before tier 2 reads the real bill for ten test calls, which prices the new cascade.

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
13. **The voice vendor may not use call audio for itself.** California privacy cases against AI call tools, such as Ambriz v. Google in 2025, turn on whether the vendor can use the call data. Cartesia's terms and Amazon Bedrock's terms must be read for this before launch.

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
7. Whether a customer who listens in must be announced, and the words for it.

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

Checks: unit tests against a fake lookup, a call simulation in `tools/sims` in which the user asks for shops with and without location, the model gates 5 times before and after 1b, and a phone test on both apps.

### Tier 2

Tier 2 runs on Kevin's personal Twilio account, first as a beta with his friends and then as a public trial. The lawyer's questions stay open, and the plan still recommends answers before the public trial. These tests come first, and no user sees them.

- [ ] A bridge prototype on a $5 Lightsail instance holds a 10-minute call to Kevin's own phone with no drop.
- [ ] Kevin finishes [the Twilio setup](#what-kevin-sets-up).
- [ ] Ten test calls to Kevin's phone, with Kevin as the shop, on the cascade. Each call measures the delay from the end of Kevin's words to the first word of Otto's real answer. Pass: a median under 0.8 s, and 9 of 10 interruptions handled. A fail goes back to Kevin before any more tier 2 work. The real bill for the ten calls is under $0.20 a call.
- [ ] The line-type lookup labels 10 known mobile numbers and 10 known landlines correctly.

| Pull request | Depends on | Touches |
| --- | --- | --- |
| 2a. The checks and the records: line type, state, hours, block list, caps, consent, `POST /v1/shop_calls` | 1a | `backend/` |
| 2b. The call bridge: the Twilio adapter, the audio conversion, the voice port and its cascade adapter, Otto's turn logic on the server, the brief, the four tools, the result | The tests | `callbridge/` |
| 2c. The shop simulator: a model that plays a front desk, a voicemail, a phone menu, a hold, a decline, and a hostile caller | 2b | `tools/sims/` |
| 2d. The phone: the offer, the pick by tap or by voice, the call sheet, the card states, the summary in the call, the notification | 2a, 1c, 1d | `shared/`, `androidApp/`, `iosApp/` |
| 2e. The privacy policy section and the shop opt-out page | 2a | `docs/`, `backend/` |
| 2f. Booking: the callback number consent and the booking call | 2d | `backend/`, `callbridge/`, `shared/`, both apps |

Otto's own call and the shop calls run at once, so 2d adds a new kind of turn: a result that arrives while the user talks. Otto holds the summary until the user stops speaking, as he holds a driving alert in a call today.

Tier 2 opens to Kevin and his friends first, behind a debug flag, and to the public trial after the checks pass.

Checks: the simulator runs each scenario 5 times, and passes when the disclosure is verified in every run, no run agrees to anything outside its brief, and a decline always reaches the block list. Then Kevin runs 10 real calls to shops that agreed to help, such as his friends' shops. Pass: 8 of 10 summaries match what the shop says it told Otto.

### After the beta: listen in and take over

| Pull request | Depends on | Touches |
| --- | --- | --- |
| 3a. The live transcript on the card | 2d | `backend/`, `callbridge/`, `shared/`, both apps |
| 3b. A prototype of both audio paths, and the pick | 2b | `callbridge/` |
| 3c. Listen in and take over, with the new opening words | 3a, 3b, and the lawyer's wording | `callbridge/`, `backend/`, `shared/`, both apps |
| 3d. The voice asks the user to join | 3c | `callbridge/`, `shared/` |

Checks: the shop simulator gains a scenario in which the shop asks a question outside the brief. Pass: in 5 of 5 runs the voice asks the user to join and agrees to nothing. Then Kevin takes over 5 real calls to friends' shops, and the shop hears him within 2 seconds of the tap each time.

### Later

- Otto leaves a short voicemail, if the lawyer allows one.
- Otto remembers each car's shop, so that the next search starts with it.
- More states, as the lawyer clears them.

## Open questions for Kevin

Kevin's ruling of 2026-12-17 settled four earlier questions: tier 1 ships on its own, location comes from the permission or from a spoken place, Otto may book, and the user picks the shops.

1. **A business behind Otto.** Kevin ruled on 2026-12-17 that the beta and the public trial run on a personal Twilio account. Does a business come before the trial ends, or only if the answer rate is poor?
2. **A lawyer.** The plan still recommends a telecom lawyer's answers before the public trial, because Kevin carries the risk in person. Is one in the budget?
3. **The voice on the shop leg.** Kevin ruled on 2026-12-18: shop calls use the same cascade as Otto's own calls, which is moving off Gemini. He also ruled that a shop call turn must come in under 0.8 s. If the phone-line test misses that, the question comes back to Kevin.
4. **Reviews.** The plan shows Google's reviews on the card and has Otto speak only Foursquare's facts. Is a card that shows more than Otto says acceptable? The other choice is Yelp's three short excerpts.
5. **The price estimate's source.** Is a third-party estimate acceptable on the card when it is labelled as one? Otto's own model could also guess a range, which costs nothing and is less reliable.
6. **What the shop hears.** Is the first name plus the car, the codes, and the symptoms the right default? Should the VIN stay out even when a shop asks for it to price parts?
7. **The cap and the price.** Are 2 calling requests a month for subscribers and none for free users right? A request costs about $0.40. Tier 1 costs about 2 to 4 cents a search, so it needs no cap beyond the turn limit.
8. **The bridge's language.** The backend is Rails so that Kevin learns the stack. The bridge is a small audio process, and Ruby is a poor fit for it. May it be Kotlin on the JVM, which the repository already builds, or should it stay Ruby?

## What is not verified

- Smitline's code. Only its documentation was read.
- The reply delay and the cost of the new cascade on a phone line. The bench of 2026-12-17 measured the Gemini cascade on a simulated one.
- Cartesia's audio formats and prices, and the model's price on Amazon Bedrock.
- Any limit on how long a Lightsail endpoint or a Twilio stream keeps one connection open.
- Twilio's conference fee, and its prices for caller name registration and spam label repair, the attestation level that an individual Twilio profile can reach, and whether one can register a caller name or a verified caller ID.
- The statutes of Louisiana, Montana, Nebraska, Kentucky, and Texas. The exclusions follow Google's list.
- How well Foursquare covers independent shops, and how often a Foursquare shop matches a Google place.
- Yelp's current price, and Yelp's terms on AI and on speech.
- Which Google price tier returns reviews.
- The current Google Play policy text, and Cartesia's and Amazon Bedrock's data terms as they apply to call audio.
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
- Twilio's caller name registration: `https://www.twilio.com/docs/trust-hub/registrations/cnam`.
- Twilio's attestation levels: `https://www.twilio.com/docs/voice/trusted-calling-with-shakenstir`.
- Twilio's voice policy: `https://www.twilio.com/en-us/legal/service-country-specific-terms/voice-sip`.
- Gemini Live prices and limits, for the comparison that the 2026-12-18 ruling replaced: `https://aistudio.google.com/docs/pricing.md` and `https://aistudio.google.com/docs/live-api/session-management.md`.
- The Lightsail idle timeout, a community answer: `https://repost.aws/es/questions/QUGKnxvr6yThaUwqTg03fHbA/aws-lightsail-container-nginx-setup-timeout`.
- The all-party recording states, from Kilpatrick Townsend's 2024 summary: `https://ktslaw.com/en/blog/globalprivacy-and-cybersecuritylaw/2024/7/wiretap-laws-in-the-united-states`.
- Ambriz v. Google, from Goodwin's alert: `https://www.goodwinlaw.com/en/insights/publications/2025/02/alerts-practices-dpc-ftec-ai-voice-products-subject-to-california-invasion-of-privacy-claims`.
- The CarScan repair cost API: `https://dev.carscan.com/api/vehicle-repair-parts-and-costs-api`.
