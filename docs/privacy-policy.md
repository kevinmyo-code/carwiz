> Kevin published this policy for the Google Play test of Otto on December 18, 2026. It is not legal advice, and no lawyer has read it. It describes the app and the backend on `dev` on 2026-12-19, the check that the app is real, added on 2026-12-21, and accounts, shared car histories, cars given to a new owner, the details of how a car was built, build sheets, the photo reader, and the website's sign-up form, added on 2026-12-22, and the counts of repairs that Otto may give other owners, the link from a repair case to its call, deeper looks and calls at Anthropic, and the 3D car, added on 2026-12-23, and what a deeper look sends and its web search, added on 2026-12-24. On 2026-12-24 it also gained the backup of car photos and the name that goes to the language model during a call, which the app already did. On 2026-12-25 it gained the section for people in Singapore.

# Otto privacy policy

Effective date: December 25, 2026

Otto is an app that turns your phone and an OBD2 adapter into a mechanic that you can talk to. This policy says what Otto collects, where it goes, how long it is kept, and what you can do about it.

Otto runs on Android phones and on iPhones. The iPhone app does less today: it connects only to Bluetooth LE adapters. Where the two apps differ, [the iPhone app](#the-iphone-app) says how.

"We" means the developer of Otto, who publishes it on Google Play as KevinWin. "You" means the person who uses the app.

## The short version

- You do not need an account to use Otto. Otto asks once what to call you, and you can decline. It keeps that name in your garage on your phone. The app asks for no email address or phone number. Our server keeps an email address only if you [ask on our website to join the test](#if-you-ask-to-join-the-test-on-our-website).
- Sign-in with Google or Apple is built but not switched on yet. Once it is, you can sign in if you choose. Our server then keeps your name and an encrypted copy of your cars, scans, maintenance log, Otto's diagnoses, and Otto's notes, so that they are the same on all your phones. Our server also holds the key to that copy. **Delete my account** deletes both. See [your account](#your-account-if-you-sign-in).
- Your cars, scans, maintenance log, and call transcripts are stored on your phone. When **Help improve Otto** is on, Otto also sends the text of each call and its log of timings, tools, and errors to our server, your rating of a call, and a repair case for each diagnosis. A repair case says what Otto thought was wrong, what the car read before and after the repair, and whether the repair worked. It can point to the text of the call that it came from. Our server keeps them for 1 year. From the repair cases, Otto may tell other owners how often a repair worked, only as counts and only from at least 5 owners. The app also sends our server Otto's diagnostic log of adapter and connection events, which our server keeps for 90 days. If you do not sign in, our server keeps none of the rest, except the words in an issue report you send and the locked copy of a car that you give to its new owner. It keeps the answer to a deeper look for up to 7 days, and an issue report for 180 days. Each issue report is also copied to a private issue tracker on GitHub.
- Android backup copies your cars, scans, maintenance log, the photo you chose for each car, and Otto's diagnoses, with the summary of readings that each diagnosis keeps, to your Google account. Otto keeps your call transcripts, its notes from your calls, its drive recordings, and its debug log out of that backup. On an iPhone, iCloud and computer backups copy your cars, scans, maintenance log, the photo you chose for each car, Otto's diagnoses, and adapters, and Otto asks iOS to leave your call transcripts, its notes from your calls, its drive recordings, and its debug log out.
- Before your first call, Otto asks your permission to send your voice and words to the AI services below. Until you agree, it sends them nothing. If you say **Not now**, no call starts.
- During a call, your voice goes from your phone to Cartesia, which turns it into text, and Otto's replies go to Cartesia to be spoken. Your words, the name you asked Otto to call you, the photos you send, and your car's trouble codes, scans, saved freeze frames, and live readings go from your phone to Anthropic, whose language model Claude writes Otto's answers. When Anthropic does not answer, they go to a Claude model on Amazon Bedrock instead. We have turned off Cartesia's use of new calls to train its models, and Anthropic does not train on them by default. Our server does not see or keep any of it, except that it passes on what was said when you say yes to a deeper look.
- When you say yes to Otto's offer of a deeper look, your car's facts, your question, and what you and Otto said in the call go through our server to a stronger language model, Claude Opus 5.6, at Anthropic. Our server never stores what was said for this. Claude may search the web about your car's problem, and Otto shows you the pages that its answer cites.
- Otto keeps no recordings of your voice.
- To check recalls and owner complaints, Otto sends your car's make, model, and year through our server to the US government's NHTSA. It never sends the VIN for this.
- Otto keeps the text of each call on your phone for 1 year, and you can delete any call sooner.
- When **Call memory** is on (older versions of the app call it **Remember between calls**), Otto keeps short notes from your calls on your phone, so that later calls can use them. After each call, the call's text goes from your phone to Amazon Bedrock once more to pick those notes. You see and delete every note in **Memory**, and you can turn the switch off.
- When you ask Otto to make a 3D car, your phone sends the photos from your walk around the car to Modal, a cloud company, which runs the program that builds it. The photos can show your license plate and your home. Otto asks before it sends them, and they are deleted when the build ends. See [when you make a 3D car](#when-you-make-a-3d-car-from-your-phone-to-modal).
- When you give a car to its new owner with a link, our server holds a locked copy of the car's history for up to 7 days. The key is only in the link, so our server cannot open the copy. See [when you give a car to its new owner](#when-you-give-a-car-to-its-new-owner-through-our-server).
- To keep scripts from posing as phones and using up Otto's paid services, the app asks Google or Apple to confirm that it is the real Otto app on a real phone, and sends the answer to our server. See [checking that the app is real](#checking-that-the-app-is-real-with-google-or-apple).
- Otto reads no location, shows no ads, and contains no advertising code. The Android app's photo reader for VINs and build sheets, made by Google, sends Google usage data, but never the photo or its text. See [the photo reader](#reading-a-vin-or-a-build-sheet-from-a-photo). When **Help improve Otto** is on, Otto sends a report to Google's Firebase Crashlytics when it crashes. See [crash reports](#crash-reports).
- **Delete my data** in Settings deletes what our server keeps about your phone, then what Otto keeps on your phone. It does not delete your account.

## What Otto keeps on your phone

This section and the ones after it describe Otto when you are not signed in. [Your account](#your-account-if-you-sign-in) says what changes when you sign in.

Otto stores these files in its private app storage. Other apps cannot read them. The iPhone app keeps fewer. See [the iPhone app](#the-iphone-app).

| What | What it holds |
| --- | --- |
| Your garage | Each car's name, its VIN, the make, model, year, fuel, engine, trim, series, body style, drive type, transmission, factory (its city, state, and country), horsepower when new, and type of truck cab decoded from the VIN, with any warning that the decode may be wrong, the factory options from a build sheet that you gave Otto, with when you gave it and the VIN it names, when Otto told you how the car was built or you closed his offer to, the last odometer reading the user gave, the last odometer reading from the car, and every scan. For a car that does not share its odometer, it also holds the distance the car reports since its trouble codes were last cleared, and how much of that was driven since you gave the mileage. It also holds the distance of the drives Otto recorded since then. Otto uses both to estimate the mileage now. It also holds the name you asked Otto to call you, or that you would rather not say. Otto reads it from your answer when it takes notes after the call, and the name goes to Otto's language model during later calls. A scan holds its time, the VIN, the trouble codes, the check-engine light state, the readiness monitors, and, when the car reports them, the odometer, the outside temperature, and the air pressure. When a scan finds a stored trouble code, it also holds the freeze frame: the code that made the car save it, and the readings the car saved with it, such as engine speed and coolant temperature. The freeze frame is stored on your phone and goes to Otto's language model during a call, like the car's scans. It is deleted with its car and by **Delete my data**. Each car also has a maintenance log: each service you told Otto about, such as an oil change, with when it was done, the mileage, what it cost, who did it, and a note, if you gave them, and whether it came from a call or the app. The log also notes when you skipped a question about a service, so that Otto waits 30 days before it asks again. Each car also keeps Otto's diagnoses. After a call about a trouble code, or about a problem with no code, such as a leak or a noise, Otto keeps the codes or the type of problem and the kinds of repair it named as likely causes, such as a vacuum leak or a mass airflow sensor, in its order, with when the call started, which version of Otto took it, and the car's last odometer reading. Otto reads them from the model's answer when it takes notes after the call, so it keeps none while **Call memory** is off. When you say a repair in the maintenance log was for a diagnosed code, the diagnosis also keeps that log entry and the kind of repair, and later scans mark it confirmed or note which codes came back, with when, and whether the car's own self-tests had finished or the codes stayed away after you said that the repair did not work. When you say in a call that a repair was done, or whether it worked, or answer that question on the car's screen, the diagnosis keeps the kind of repair, your answer, and when you gave it. Otto may ask you once or twice, at the start of a call, whether a repair worked, and the diagnosis keeps when he asked. Each diagnosis also keeps what the car said around it and after its repair: the trouble codes, the freeze frame, the outside temperature and air pressure, and a summary of the engine readings from one drive. The summary is the lowest, middle, and highest value of each reading and how many values it covers. The diagnosis also records whether it was sent to our server, or will be. When **Help improve Otto** is on, Otto sends a copy as a [repair case](#repair-cases). A car keeps its newest 20 diagnoses. A diagnosis is deleted from your phone with its car and by **Delete my data**. |
| Drive recordings | While Otto is connected to a car in your garage on a drive, it records every 10 seconds whichever of these readings the car reports: coolant temperature, the fuel trims, vehicle speed, and the car's voltage. It also records the trouble codes that the car set during the drive, and when the drive started and ended. The recordings stay on your phone and are not sent anywhere. When **Help improve Otto** is on, a [repair case](#repair-cases) can hold a summary of the engine readings from one drive before the diagnosis and one after the repair: the lowest, middle, and highest value of each, and how many values it covers. The summary leaves out vehicle speed and the times of the drive. Otto keeps each recording until you delete it. It deletes a car's recordings with the car, and deletes them all with **Delete my data**. Otto records nothing for a car that is not in your garage. |
| Your adapters | For each adapter: its Bluetooth address, its name, the identity text it reports, and how it answered Otto's set-up commands. Otto also remembers which adapter you connected last, so it can reconnect after a restart. |
| Past calls | The text of each call: what you said or typed, what Otto said, when each line was said, and a note where you sent a photo. Each call also records when it started, how long it lasted, which car it was about, and which version of Otto took it. The photo itself is not kept. If you rate a call, it also keeps your rating: thumbs up, thumbs down with the reason you picked, or that you closed the question. When **Help improve Otto** is on, Otto sends a thumbs up or a thumbs down, with its reason, to our server after the call's text. It never sends that you closed the question. See [call ratings](#call-ratings). |
| Otto's notes from your calls, and what you type in **Memory** | A short profile of how you deal with your car: how much you do yourself, your tools, how much detail you want, whether you prefer a shop, roughly the most you want to spend on one repair, and the name of the shop you trust, with its town or street if you said it, each with the call that set it, or when you typed it; short facts about you, such as how you use your car; short facts about each car in your garage; open issues on each car, such as a noise you described, with whether each is still open; and a one-line note for each call. Each note records which calls it came from, by the time each call started. Otto also records, for each call made while **Call memory** is on, when it started and whether notes were taken from it, without any words. See [Otto's memory](#ottos-memory). |
| Settings | Your appearance choice, your "Help improve Otto" choice, your "Call memory" choice, your "Recall alerts" choice, and your "Car alerts" choice. |
| An install token | A random code that lets the app use our server. It is encrypted with a key that stays in your phone's secure key store, a part of the phone that keeps keys from being copied out. |
| A debug log | Technical events, such as Bluetooth connections, adapter replies, and how long each step of a call took. It can hold your adapter's name and Bluetooth address, and those of other Bluetooth devices that Otto saw while it searched for your adapter. It does not hold your VIN, the names you give your cars, or the words of your calls. It is at most about 3 MB, and the oldest part is deleted as new lines are added. |
| Car photos | A photo you choose for a car in your garage, shown on its screens. Otto never sends it anywhere, but your phone's [backup](#backup-and-a-new-phone) in your Google account copies it, and it can show your license plate or your home. It is deleted with its car and by **Delete my data**. |
| Photos from a walk around your car | The photos that Otto takes for [the 3D car](#when-you-make-a-3d-car-from-your-phone-to-modal), up to 108 for each car, and where you stood around the car for each one. They hold no location. They stay on your phone until you tap **Start over**, delete the car, or use **Delete my data**. |
| 3D cars | The 3D model of a car in your garage, and how far its build is. It is deleted with its car and by **Delete my data**. |
| Damaged-file copies | If Otto finds your garage file damaged, it keeps a copy of the damaged file. If it finds your call history or its notes from your calls damaged, it keeps one copy of each and deletes it after 30 days. |

You can send a photo in a call in two ways. A photo that you take with the camera is saved to a temporary file, read once, and deleted. If Otto is closed while the camera is open, the file stays until the next camera photo or **Delete my data**. A photo that you choose with Android's photo picker is read from your gallery, and Otto does not copy or change the original. Otto shrinks each photo and saves it again as a new JPEG before sending it. Saving it again is meant to drop the photo's metadata, such as where it was taken, but no test checks this yet. The photo stays in memory only until the call ends.

Otto keeps a damaged garage file copy until **Delete my data** or until you uninstall Otto.

## What leaves your phone

### During a call, from your phone to Cartesia, Anthropic, and Amazon Bedrock

Otto's voice runs on two services and a backup. Cartesia turns your speech into text and turns Otto's replies into his voice. Anthropic runs Claude, the language model that writes Otto's answers. The backup is another Claude model, which runs on Amazon Bedrock, a service of Amazon Web Services. The app asks it for an answer when Anthropic turns a request down, fails, or stays silent for 3 seconds, and when our server has no key for Anthropic. The backup then gets the same request, so Anthropic and Amazon can both receive it. Older versions of the app ask only Amazon Bedrock. The app sends each request straight from your phone, with a short-lived key that our server gives it. So Cartesia, Anthropic, and Amazon see your phone's network address. Our server does not see what the app sends them. Only when you say yes to [a deeper look](#a-deeper-look-through-our-server-to-anthropic) does the app also send our server what you and Otto said in the call, to pass on to Anthropic.

Before your first call or chat, both apps show a screen that names Cartesia, Anthropic, and Amazon Bedrock, and says what each receives. It also says that a deeper look sends Claude your car's facts and what you and Otto said in the call, and that Claude may search the web. Otto starts the call only when you tap **Agree and continue**. **Not now** starts no call and sends nothing. Otto remembers your answer on the phone and asks again if it starts sending your calls to a new service or sends more of them.

| What is sent | To | Why |
| --- | --- | --- |
| The sound from your microphone during a call | Cartesia | Cartesia turns your speech into text. |
| Your words and Otto's earlier replies in the call | Anthropic, or Amazon Bedrock | The language model writes Otto's answer. |
| The name you asked Otto to call you, if you gave one | Anthropic, or Amazon Bedrock | Otto can call you by your name. |
| The car's name that you chose, its make, model, year, fuel, engine, trim, series, body style, drive type, transmission, factory (its city, and its state or country), horsepower when new, and type of truck cab, up to 40 factory options from a build sheet that you gave Otto, any warning that the VIN decode may be wrong, the time of its last scan, its trouble codes with their meanings, and which readings failed | Anthropic, or Amazon Bedrock | Otto answers about your car. Otto does not send the VIN. If you read a VIN out in a call to save it, it goes with your words. |
| When the car has two or more scans, its scan history: the dates of its first and last scan and how many there are, for each trouble code when it was first seen, when it came back, and since when it has not shown, and the car's odometer readings at the start and end of that span | Anthropic, or Amazon Bedrock | Otto answers how long a code has been there and how far the car went between scans. |
| The car's newest saved freeze frame: the code that saved it, whether that code is still stored, the date of the scan that read it, and up to five of its readings | Anthropic, or Amazon Bedrock | Otto answers what the car was doing when the code was stored. |
| The car's maintenance log, with what each service cost, who did it, and your note, if you gave them, and which services Otto has not asked about yet | Anthropic, or Amazon Bedrock | Otto answers about your car's upkeep and asks about the services it does not know. |
| Live readings from the car during the call, such as speed, engine speed, coolant temperature, and fuel trims | Anthropic, or Amazon Bedrock | Otto explains how the car runs, including on the road. |
| When you have trouble with the app or the adapter and Otto checks for you: the app's version, your phone's Android or iOS version, whether an app update is waiting, whether Bluetooth, notifications, and the microphone are allowed, whether Bluetooth is on, Android's battery setting for the app, whether the adapter is connected, and when its link dropped. It never includes the adapter's name or address | Anthropic, or Amazon Bedrock | Otto helps you fix the app or the adapter. |
| Photos that you send in the call, from the camera or from your gallery | Anthropic, or Amazon Bedrock | Otto says what it sees. |
| Otto's replies | Cartesia | Cartesia turns the text into Otto's voice. |

Otto sends microphone sound only while a call is on.

Cartesia's privacy policy, at <https://cartesia.ai/legal/privacy>, says that Cartesia may use the content it receives, including voice recordings and text, to train and improve the models behind its services. It lets a customer ask it to stop, and it does not say how long it keeps the content. We read it on 2026-12-18. On 2026-12-22 we turned off **Model Training** in Otto's Cartesia account, which Cartesia says excludes future requests from model training. Cartesia may have trained on calls from before that.

Anthropic does not use what the app sends to train its models by default. It deletes what it receives and what it answers within 30 days, but keeps text that its safety systems flag for longer. [A deeper look](#a-deeper-look-through-our-server-to-anthropic) gives Anthropic's own words and the links to them.

Amazon says that "Amazon Bedrock never shares your data with model providers or uses it to train foundation models", at <https://aws.amazon.com/bedrock/security-privacy-responsible-ai/>. Its data retention page, at <https://docs.aws.amazon.com/bedrock/latest/userguide/data-retention.html>, says that AWS may keep inputs and outputs to detect abuse. We read both on 2026-12-18.

Our server keeps, for each call, how many seconds you talked, so that it can limit talk time each day. See [what our server keeps](#what-our-server-keeps).

When **Call memory** is on, the facts of a call also hold some of Otto's notes from earlier calls: up to 8 facts about you; for the car of the call, up to 5 facts, up to 3 open issues, and the notes of the last 2 calls from the past 14 days; and a line when Otto has not yet taken, or could not take, notes from a call in the past year. Notes about your other cars are not sent. When the switch is off, no notes are sent.

When you ask Otto on a call to forget a note or delete a past call, the app sends the language model a list to pick from: up to 40 of your notes, or the date and car of up to 40 past calls. Otto takes no notes from that call.

### After a call, to remember it, from your phone to Amazon Bedrock

This happens only while **Call memory** is on. It is separate from **Help improve Otto**: one switch does not change the other.

After a call ends, and while no other call is on, the app sends these straight from your phone to the backup language model on Amazon Bedrock, with the same short-lived key that our server gives it for calls. The model answers with a one-line note on the call, at most 5 short facts or issues to remember, any profile field that you stated plainly in the call, when Otto discussed a trouble code or a problem with no code, the codes or the type of problem and the kinds of repair Otto named, most likely first, and, when you said that a repair was done, the kind of repair and whether it worked. The app checks each one, refuses any that looks like it holds a VIN, a card, account, or phone number, or an adapter address, and keeps the rest only on your phone.

| What is sent | Why |
| --- | --- |
| The text of the call: what you said or typed, what Otto said, and a note where you sent a photo, without the photo. A long call is cut to 16,000 characters, Otto's lines first. | The model picks what to remember from your own words. |
| The car's name that you chose, when the call was about a car in your garage | The model keeps facts about that car apart from facts about you. Otto does not send the VIN. |
| Otto's notes about you and about that car, with a short code for each, and your profile | The model updates or closes a note instead of adding a second copy. |

- The app does not send a call in which you never said a line of 4 or more words, a call about a guest car, or a call whose garage car changed while it ran, such as a car deleted during the call. A call in which you add your first car counts as a call about that car.
- Our server gives the app a key only while you have talk time left that day, as for a call. A call that waits for a key is sent later.
- If the model does not answer, the app tries the same call again, up to 3 times in all. A call that never reached Amazon is sent again later. A call that you delete before it is sent is never sent.
- Turning **Call memory** off stops a call that is being sent, and the app never sends the calls that were waiting.
- Our server does not see the call's text, the car's name, the notes, or the model's answer, and it does not count the calls sent this way.

Amazon's terms for Bedrock apply, as described in [during a call](#during-a-call-from-your-phone-to-cartesia-anthropic-and-amazon-bedrock). Amazon sees your phone's network address.

Earlier versions of the app sent these through our server, with our key, to Google's `gemini-3.5-flash-lite` model instead, at most 20 calls a day for each install. What Google does with what those versions sent is set by the Gemini API Additional Terms of Service, effective March 23, 2026, at <https://ai.google.dev/gemini-api/terms>, which leads to <https://aistudio.google.com/docs/terms>. We read them on 2026-12-15. Their "Paid Services" section applies when "accessing the API through a Cloud Project associated with an active billing account". For paid use they say:

> When you use Paid Services, including, for example, the paid quota of the Gemini API, Google doesn't use your prompts (including associated system instructions, cached content, and files such as images, videos, or documents) or responses to improve our products, and will process your prompts and responses in accordance with the Data Processing Addendum for Products Where Google is a Data Processor.

> For Paid Services, Google logs prompts and responses for a limited period of time, solely for detecting and preventing violations of the Prohibited Use Policy to maintain the safety and security of the Services, and any required legal or regulatory disclosures. This data may be stored transiently or cached in any country in which Google or its agents maintain facilities.

So Google does not use the call text, the car's name, or the notes sent to it to improve its products, and it keeps them only for a limited time, to detect misuse and for legal disclosures. The terms do not give that time. Google sees our server, not your phone. The Data Processing Addendum is at <https://business.safety.google/processorterms/>. Kevin confirmed billing is on, 2026-12-15: the server's Gemini key belongs to a Cloud project with an active billing account, so the paid terms above apply.

### A deeper look, through our server to Anthropic

Otto offers a deeper look when you ask for one, when your car shows two or more trouble codes while the adapter is connected, when you question his answer, or when what you say describes a hard case, such as a new part that did not fix the problem or a shop that could not find it. The app finds a hard case on your phone. Only when you hear the offer to its end, without talking or typing over it, and then answer with a plain yes, such as "yes" or "go ahead", does the app send these to our server, and our server send them to a stronger language model, Claude Opus 5.6, which Anthropic runs, with our key. Anthropic may answer with another of its Claude models when a safety check stops Opus. When Anthropic cannot run it, the deeper look fails, and Otto tells you. Until December 24, 2026, our server could then send the car's facts and your question to Google's `gemini-4-neon` instead, under the paid Gemini terms described in [after a call](#after-a-call-to-remember-it-from-your-phone-to-amazon-bedrock). The app decides from your words, not from the AI model's, whether you said yes. If you hang up while a deeper look runs, our server may still finish it and keep the answer for 7 days.

| What is sent | Why |
| --- | --- |
| The car's name that you chose, its make, model, year, engine, fuel type, and odometer reading | The model reasons about your exact car. Otto does not send the VIN, and our server refuses a request that holds one. |
| The trouble codes with their meanings, the freeze frame, the on-board monitor test results, and a summary of the live readings from the last minute | The model reasons over all of the car's facts together. |
| Your question, in one sentence | The model answers what you asked. |
| What you said or typed and what Otto said in the call so far. The app leaves out photos and the answers of its tools, and it leaves out the middle of a long call. The app also leaves out words that look like a VIN, and our server drops a line that still holds one | The model reads how you described the problem, what was already tried, and what a shop said. This goes only to Anthropic, never to Google. Our server passes it on, and never stores or logs it. |
| Why the deeper look ran, such as that you asked for it | Our server counts deeper looks and records why each one ran. |

Claude may search the web for cases like your car's. Anthropic runs the search. It may send short search words that Claude writes, not the call's words, to the company that runs its web search. Our instructions tell Claude to leave names, places, phone numbers, license plates, and VINs out of the search words. We cannot guarantee that it always does. Otto shows the pages that the answer cites, with links. When you open one, your browser goes to that website, under that website's own privacy policy.

Anthropic sees our server, not your phone. Anthropic says about its commercial products, such as the API that our server uses, that "By default, we will not use your inputs or outputs from our commercial products" to train its models, at <https://privacy.claude.com/en/articles/7996868-is-my-data-used-for-model-training>. It deletes what it receives and what it answers within 30 days, but keeps text that its safety systems flag as breaking its rules for up to 2 years, or longer when the law requires it. See <https://privacy.claude.com/en/articles/7996866-how-long-do-you-store-my-organization-s-data>. We read both on 2026-12-23.

### VIN decoding, from your phone to the US government

When a car in your garage has a VIN, Otto sends the VIN straight from your phone to the vPIC service of the US National Highway Traffic Safety Administration (NHTSA). NHTSA returns details of the car. Otto keeps the make, model, year, fuel, the engine's size, cylinders, engine code, layout (such as V6), and induction (turbocharged or supercharged), and the trim, series, body style, drive type, transmission, type of truck cab, horsepower when new, and the city, state, and country of the factory that built it. It also keeps any warning from NHTSA that the VIN's check digit or model year looks wrong. This request does not go through our server. NHTSA's privacy policy is at <https://www.nhtsa.gov/privacy-policy>.

### Reading a VIN or a build sheet from a photo

You can take a photo of a VIN, and take or choose a photo of a build sheet or window sticker. Your phone reads the photo by itself. The photo and the text in it are not sent anywhere, and Otto does not keep the photo. On Android, a photo that you take is saved to a temporary file and deleted once it is read, or when you leave the screen. Otto keeps the VIN or the options only when you tap **Save**. Check the list of options first, and remove any line that you do not want Otto to keep, such as a name or an address.

- **On Android**, Google's ML Kit reads the photo. Google Play services downloads the part that reads text and barcodes. ML Kit sends Google data about how it is used, for diagnostics and usage analytics: the phone's maker, model, and Android version, Otto's name and version, ids for the install or the device, how long a read took, the image's format and size, and error codes. It does so whether or not **Help improve Otto** is on. Google says that this data is encrypted on its way and that ML Kit does not pass it to third parties. [Google's list](https://developers.google.com/ml-kit/android-data-disclosure) has the details. We read the version of 2026-10-10.
- **On an iPhone**, Apple's own Vision software in iOS reads the photo.

### Recall lookups, through our server to the US government

During a call, and when you open **Recalls and complaints** on a car's page, Otto looks up the safety recalls and owner complaint counts for your car, so that it can tell you about known issues. The home screen looks them up too, for [a car that is not yours](#when-you-check-a-car-that-is-not-yours). The app sends only the car's make, model, and year to our server, with your install token. It does not send the VIN, the car's name, the odometer reading, the trouble codes, or anything you said. Our server asks the API of the US National Highway Traffic Safety Administration (NHTSA) with the make, model, and year, a generic client name, and nothing about your install. NHTSA's privacy policy is at <https://www.nhtsa.gov/privacy-policy>.

The records that come back are public NHTSA data. Otto keeps them in memory only and stores none on the phone. On a call they reach Otto's language model as part of the call, like the car's other facts. Our server's request logs record the address requested, and that address holds the make, model, and year.

### Recall alerts, from your phone to our server and Firebase

When **Recall alerts** is on, Otto tells you about a new safety recall for a car in your garage with a notification. To do that, the app sends our server, with your install token:

- a push token, a random code from Firebase Cloud Messaging that lets our server address a notification to this copy of the app,
- each garage car's year, make, and model, at most 10 cars, never its VIN, its name, or its odometer,
- your phone's time zone, so that no notification arrives between 9 PM and 8 AM,
- the app's version and platform, and whether **Recall alerts** is on.

Once an hour, our server looks up each car's recalls with NHTSA, as in [recall lookups](#recall-lookups-through-our-server-to-the-us-government). When NHTSA lists a recall that the car did not have before, the server sends one notification through Firebase Cloud Messaging, a service of Google. On an iPhone, Firebase hands it to Apple's push service. The notification holds the car's year, make, and model and the recalled part. Otto sends at most one notification a day. Google's privacy policy is at <https://policies.google.com/privacy>, and Firebase's privacy and security page is at <https://firebase.google.com/support/privacy>.

The Firebase Cloud Messaging library on the phone gets its push token from Google. Otto turns off Firebase's automatic data collection and uses no Firebase Analytics.

Turn **Recall alerts** off in **Settings** to stop recall notifications. The server then stops looking up recalls for your cars. **Delete my data** deletes the push token and the car list from our server.

### When you check a car that is not yours

You can check a car that is not yours, such as a friend's car or a car you might buy, on the home screen or in a call. Pick **Other car** first, or tell Otto about the car in a call. Otto calls it a guest car. A guest car is never added to your garage, and nothing Otto reads from it is saved on your phone, with one exception: if the adapter reads a VIN that belongs to a car in your garage, the scan is saved on that car as usual.

- What you tell Otto about the guest car, such as its make, model, and year, goes to Otto's language model during the call, like your own car's facts.
- If you give Otto the guest car's VIN, or the adapter reads it, Otto sends it straight from your phone to NHTSA's vPIC service to [decode it](#vin-decoding-from-your-phone-to-the-us-government), as it does for your own cars. Otto keeps the VIN, the decoded details, and what the adapter read in the phone's memory. They are gone when you tap **Check a different car**, when the app stops, or when you delete your data. When you call Otto with **Other car** picked, they go to Otto's language model during the call, also when you typed or read them before the call. The VIN itself does not.
- Otto keeps a VIN that the adapter reads in the phone's memory, so that it knows the car again and saves none of its scans after the call. That VIN is gone when the app stops or when you delete your data. Otto does not send it to our server, Cartesia, Anthropic, Amazon, or Google.
- A VIN that you type on the home screen goes only to NHTSA's vPIC service. A VIN that you say or type in a call is part of your words. Like the rest of what you say, it goes to the services that run the call, but not with a deeper look, and it stays in the call's transcript on your phone. When **Help improve Otto** is on, our server drops any line of the transcript that looks like it holds a VIN.
- The guest car's trouble codes, freeze frame, monitor results, and live readings go to Otto's language model during the call, as your own car's do.
- The guest car's odometer reading, if the car reports it, goes to Otto's language model during the call. For a car you might buy, Otto also reads how far it has been driven and how many times it has warmed up since its trouble codes were last cleared, and that goes to the language model too. The app saves none of these figures, except in the call's transcript, which keeps whatever Otto says aloud.
- Recall lookups for the guest car send only its make, model, and year to our server, as for your own cars. The home screen makes this lookup as soon as it knows the car, without a call.
- The home screen links to the sites of NHTSA, NICB, and VinAudit. A link opens in your browser and holds nothing about you or the car. If you type the VIN there, that site's own policy applies.
- The debug log notes only whether the guest car's VIN was read or given. It never holds the VIN, a hash of it, or the guest car's make and model.
- The call's transcript is kept like any other call. Past calls shows the guest car's make, model, and year as the car the call was about.

### When you open the home screen, to our server and Anthropic

When the home screen opens, the app gets ready for your next call, so that the call connects faster. It asks our server where Otto's language model runs, with your install token. If it has no install token yet, it registers for one first. Once you have agreed to the AI services, it then opens a connection to Anthropic with an empty request, so Anthropic sees your phone's network address. When our server has no key for Anthropic, the connection goes to Amazon Bedrock instead. Older versions of the app always connect to Amazon Bedrock, and versions from before December 22, 2026 do it before you agree, too. None of this holds anything about you, your car, or your calls. Asking our server can also start [the check that the app is real](#checking-that-the-app-is-real-with-google-or-apple). Our server's request logs record the time and the address requested, with no IP address.

### Checking that the app is real, with Google or Apple

Otto's calls use services that we pay for. So our server checks that a request comes from the real Otto app on a real phone, not from a script. The check runs in the background when the home screen opens, and when the app asks our server for the short-lived keys of a call. Once your phone passes, the check does not run again, unless you reinstall Otto or use **Delete my data**.

- **On Android**, the app asks Google's Play Integrity service, through Google Play on your phone, for a signed answer about the app and the phone. The app gives Google only a one-time code. Google says that it also collects details of the app, such as its package name, version, and signing certificate, whether the Google accounts on the phone have a Google Play license for Otto, and details of the phone, including a certificate and a token that Google Play services makes. Google says that it encrypts this data, passes it to no third party, and deletes it after a fixed time. We read this on 2026-12-21, at <https://developer.android.com/google/play/integrity/terms>. The app sends the signed answer to our server, and our server asks Google to read it.
- **On an iPhone**, the app uses Apple's App Attest. Your iPhone makes a new key, and Apple certifies that the key belongs to the real Otto app on a real iPhone. The app gives Apple only a one-time code. The app sends the certificate to our server, which checks it without asking Apple.

Google or Apple sees your phone's network address. Otto sends them nothing about you, your car, or your calls. If the phone cannot get an answer, the app sends our server one word that says why, such as that Google Play is missing.

Our server keeps the result, not the signed answer or the certificate. See [what our server keeps](#what-our-server-keeps).

### When you share a car's history, to our server

When you share a car's history as a PDF, Otto sends our server a fingerprint of the file: a short code worked out from it, which can't be turned back into the file. Our server signs the fingerprint with the time and whether the app passed the check that it is the real Otto app, and sends that back. It keeps neither the fingerprint nor the file.

Anyone you give the PDF to can check on our website that the file has not been changed since our server signed it. The check does not show that what the PDF says is true. The file stays on their device. Their browser works out the fingerprint again and sends it to our server with the signature from the file, and our server answers and keeps neither.

You choose what the PDF shows and who gets it. It shows the VIN unless you turn that off.

### When you make a 3D car, from your phone to Modal

You can walk around your car while Otto takes photos, and have them made into a 3D model that you can turn on your screen. The photos stay on your phone until you tap **Make the 3D car** and then **Send**.

- **What is sent.** Up to 108 photos of your car, and a list with the photo's size, the camera's focal length, where you stood around the car, how the phone was tilted, and the time, for each photo. They hold no location, no VIN, and no name. They show whatever was in the picture, which can be your license plate, your home, your street, and people who walked by.
- **Where they go.** Straight from your phone to Modal, a cloud company in the United States that runs our program on its computers. Those computers can be in another country. We use Modal only to build the car. The photos do not pass through our own server.
- **What happens to them.** A program finds the car in the photos and builds the model. No person looks at them, and we do not use them to train anything. Everything around the car is cut away, but a license plate can still be readable on the finished model.
- **How long.** The photos are deleted as soon as the build ends, also when it fails. If a build never starts or never ends, they are deleted after about 1 day. The finished 3D car is deleted from Modal once your phone has it, or after 7 days if your phone never fetches it.
- **What our server keeps.** A record of each build, without photos. See [what our server keeps](#what-our-server-keeps).

### When you give a car to its new owner, through our server

When you sell a car, you can send its history to the new owner's Otto with a link. Nothing is sent until you tap **Make the link**.

Your phone first locks a copy of the car with a key that it makes for this link. Then it sends the locked copy to our server. The key is only in the link, and the link's page never passes the key to our server. Your phone keeps the link with the car, so that you can send it again, and a [backup of your phone](#backup-and-a-new-phone) can hold it too. We cannot see that backup. So our server holds a copy that it cannot open.

- **What the new owner gets:** the VIN, the car's make, model, year, and other details, its mileage, how often you set each service to come due, its scans with their trouble codes and freeze frames (only the newest ones when there are thousands), when codes were cleared, and the repairs and services in the maintenance log, with their dates and mileage. If you typed something personal as the name of a repair, it goes too.
- **What stays with you:** your name for the car, what you paid, who did the work, your notes, Otto's diagnoses, what Otto remembers, your calls, your photos, and your drive recordings.

The link works once, for 6 days. Anyone who has the link can take the history, so send it only to the new owner. The app you send it with, such as your messages, sees the whole link.

Our server deletes the locked copy when the new owner's phone has saved the car, when you tap **Cancel the link**, or when you use **Delete my data**. It deletes any other copy within 7 days. Deleting the car from your garage does not cancel a link that you already sent. A [nightly copy of our database](#what-our-server-keeps) can hold the locked copy for up to 8 more days, and nobody can open it there either.

Our server tells the new owner's app when you sent the car and whether your phone passed the check that it runs the real Otto app. It does not tell the new owner who you are, or tell you who took the car. It tells you when their phone has saved it. If you sign in, our server also makes sure that you do not use up the link on another phone of yours. Once the new owner has the history, it is theirs, and we cannot take it back.

### Issue reports you send, to our server and GitHub

You can report a problem with the app or share an idea in two ways, on Android and on iPhone:

- **In a call.** Ask Otto to report an issue, or tap **Report an issue** in **Settings** and then **Call Otto**. Otto asks what went wrong, reads back a one-line summary, and shows it on a card. The app sends the report only when you say yes to the summary, say to send it, or tap **Send** on the card. The report holds the summary, the text of what you said about the issue, the app's version, and whether the phone runs Android or iOS. The text of what you said starts when Otto asked what went wrong. If you described the issue without being asked, it is the last 3 things you said. For a problem, the report also holds the debug-log marks of your last 5 turns, which time each step of a turn and hold no words and no audio.
- **Typed.** Tap **Report an issue** in **Settings**, then **Write**. You choose problem or idea and type it. The app sends what you typed, the app's version, and whether the phone runs Android or iOS when you tap **Send**.

The app adds no VIN, name, or location, though your own words may hold a name or a place if you wrote or said one. If your words hold a VIN, written as one code or split by spaces or dashes, the app replaces it with "[VIN]" before it sends the report, and our server refuses a report that still holds one. If our server cannot be reached, the app keeps the report on your phone for up to 30 days and sends it when it can. A report that waits is not in your phone's backup, and **Delete my data** deletes it. An install can send 10 a day.

Our server copies each report it keeps into an issue in a private GitHub repository that only our team can read. The issue holds the report, the time, and a short code made one way from the install id, which cannot be turned back into it. It holds no install token. GitHub, owned by Microsoft, stores it under its own terms.

Our team reads the reports. Nobody replies to them. The **Help improve Otto** switch does not affect reports: you choose each time. A report is a copy, so deleting the call on your phone does not delete it. **Delete my data** and **Delete my account** delete the report on our server at once, and our server deletes its GitHub issue within a day. If GitHub does not answer, our server tries again each day until the issue is gone.

### A debug log, only when you choose

The OBD adapter screen has a **Share debug log** button. It opens your phone's share menu with the log file, and you choose the app and the person who receives it. Otto never sends the log file on its own. While **Help improve Otto** is on, Otto sends some of the same lines to our server. See [diagnostic logs](#diagnostic-logs).

### If you ask to join the test on our website

Otto's website has a form that asks for a place in the test. It asks for your name, your email address, whether you have an Android phone or an iPhone, and your car's make and year. If you choose, you can also say what brings you there: car owner, mechanic, or recruiter.

- **Why.** We use your answers only to pick testers and to email you about the test. The form does not give you the app. If we pick you, we add your email address to the tester list on Google Play, or in Apple's TestFlight for an iPhone, and email you an invite.
- **Where.** Your answers go to our server in the United States, with the time you sent them. Only Otto's developer can read them, with an admin key. Nothing links them to what the app keeps. We do not sell them. If we pick you, Google or Apple gets your email address for its tester list, and nobody else gets any of your answers.
- **How long.** We delete them when the test ends, or sooner if you email us and ask. A daily job deletes anything older than 1 year. If you ask again with the same email address, we keep your first answers and count the later request. To change an answer, email us. **Delete my data** in the app does not reach them, because they are not linked to the app.
- **The page itself.** The website sets no cookies and has no analytics. The company that hosts it and our server see your network address, as with any web page. Our server uses it only to limit how many requests one address can send in an hour, and does not store it.

## What our server keeps

Our server runs on Amazon Web Services in Ohio, in the United States. Its database is encrypted at rest, which means the data is stored on disk in encrypted form.

| What | Why | How long |
| --- | --- | --- |
| A random install id, a fingerprint of your install token, and the time the install was registered | To check that requests come from the Otto app. The install id is a random code that the server gives each copy of the app. The fingerprint is a one-way code made from the token. The server can check a token against it, but cannot turn it back into the token. | Until the install is deleted. |
| The result of the check that the app is real: the install id, Android or iPhone, whether it passed, the reasons if it did not, the time, the app's build number, and Google's words for its verdicts on the app, the phone, and the Google Play license, or, for an iPhone, which kind of build Apple certified | To keep scripts from posing as phones and using up services that we pay for. | Until the install is deleted. A newer result replaces an older one. |
| For each voice turn: the install id, a random turn id, the day, and how many requests and charges it used | To enforce the daily limit on voice turns. | 1 year, then deleted by a daily job, or sooner if the install is deleted. |
| For each call: the install id, a random call id, the day, and how many seconds you talked | To limit talk time each day. | 1 year, then deleted by a daily job, or sooner if the install is deleted. |
| For each call that an earlier version of the app sent to be remembered: the install id, an id made from the time the call started, the day, and how many requests and charges it used | To limit these to 20 a day for each install. | 1 year, then deleted by a daily job, or sooner if the install is deleted. |
| For each deeper look: the install id, why it ran, the day, whether it failed, the answer, the titles and web addresses of the pages that the answer cites, and a keyed one-way code made from the car's name, its trouble codes, and what you said | To give the same answer again for the same car, codes, and words without a second charge, and to limit deeper looks to 3 a day. The server never stores the car's name, the codes, the facts, your question, or what you and Otto said. | The answer, the pages, and the keyed code: 7 days, then deleted by a daily job. The rest: 1 year, then deleted by a daily job. |
| If you asked on our website to join the test: your name, email address, kind of phone, car make and year, what brought you there if you said, and the time | To pick testers and to email you about the test. | Until the test ends or you ask us to delete it, and at most 1 year. |
| For each 3D car you asked for: the install id, a random build id, whether it is waiting, ready, or failed and why, how many photos it used, how many seconds it took, and the times it was asked for and finished. It holds no photos and does not say which car it was. | To limit how many 3D cars a phone can make each day, to tell your phone when the car is ready, and to know what a build costs. | Until the install is deleted. |
| Issue reports you sent: the install id, whether it is a problem or an idea, the summary, the text of what you said or typed, the app's version, the platform, the time, a random id for the report, the number of its GitHub issue, and for a problem sent in a call the debug-log marks of the last 5 turns | So that our team can read it and improve Otto. Nobody replies to it. | 180 days, then deleted by a daily job. Its copy as a GitHub issue stays until our team deletes it. See [issue reports](#issue-reports-you-send-to-our-server-and-github). |
| Call transcripts sent while **Help improve Otto** was on: the install id, the call's start time and length, each line that you or Otto said with when it was said, a note where you sent a photo, the names of the tools Otto used, the app's version, the platform, the time it was sent, the call's log, the car at the start of the call, each tool's answer, how many lines and answers were dropped because they looked like they held a VIN, and your rating of the call, if you gave one. The call's log holds how long each step of each turn took, which speech and language services answered, each tool Otto used with what it was asked, and any errors. The car holds its year, make, model, engine size, fuel, and the trouble codes from its latest scan. It holds no audio, no location, no VIN, and no name you gave the car. | To train and improve Otto, and to check the quality of Otto's answers and how fast he answers. See [call transcripts](#call-transcripts-and-help-improve-otto). | 1 year from when it was sent or when the call started, whichever is earlier, then deleted by a daily job. |
| Repair cases sent while **Help improve Otto** was on: the install id, a random id for the diagnosis, the car's year, make, model, engine size, fuel, transmission, and mileage at the diagnosis, rounded to 5,000 miles, the trouble codes of the diagnosis or its type of problem, such as a leak, the kinds of repair Otto named in his order, the kind of repair that was done, what it cost, if you said, whether it worked, whether a scan or your own answer showed that, how sure we are of that result, the whole days from the repair to that result, which codes came back, the version of Otto that made the diagnosis, which of the call transcripts above it came from, if Otto sent that call, the app's version, the platform, and the times it was first and last sent. For the time around the diagnosis and the time after the repair, it also holds the trouble codes, the freeze frame, the outside temperature and air pressure, if the car reports them, and a summary of the engine readings from one drive. The codes and the freeze frame can come from an older scan if the car's codes have not changed since. It holds no VIN, no name, no location, no recording, no words from your calls, and no dates of the diagnosis, the repair, the scans, or the drives. | To measure how often Otto's first guess and his first three guesses were right, by car, by kind of problem, and by version of Otto. To read the call behind a guess, and to test new versions of Otto on it. To see which diagnoses still wait for a result. To learn what the car read before and after each repair. To tell other owners how often a repair fixed the same problem, from at least 5 owners of similar cars. See [repair cases](#repair-cases). | 1 year from when it was last sent, then deleted by a daily job. |
| Diagnostic logs sent while **Help improve Otto** was on: the install id, a random id for each batch, the app's version, the platform, how many lines the phone dropped, the time it was sent, and each line with its time and kind. See [diagnostic logs](#diagnostic-logs) for what a line holds. | To find and fix problems with adapters, Bluetooth connections, scans, and drive watching across all phones. | 90 days from when it was sent, then deleted by a daily job. |
| For each recall lookup: the install id, the hour, and how many lookups the install made in that hour | To limit recall lookups to 30 an hour for each install. | Until the install's next lookup in a later hour, or until the install is deleted. |
| Request logs: the time, the address requested, and how long each step took. For a recall lookup, the address holds the car's make, model, and year. The logs hold no IP address. | To run and fix the server. | Up to 4 days. Amazon Lightsail, which runs our server, keeps the latest 3 days of logs and replaces older entries. |
| For recall alerts: the install id, the push token, the platform, the phone's time zone, the app's version, whether **Recall alerts** is on, each garage car's year, make, and model, the NHTSA campaign numbers already known for each car, and the time of each notification sent | To send a notification only for a recall that is new for that car, at most once a day and not at night. See [recall alerts](#recall-alerts-from-your-phone-to-our-server-and-firebase). | Until the app sends a new list, Firebase says the push token no longer works, or the install is deleted. |
| For each car you give to its new owner: a random code, the install id of your phone and of the phone that took it, a one-way code that lets the server check the link, when it was sent and taken, and the locked copy of the car, which our server cannot open | To hand the car to its new owner. See [when you give a car to its new owner](#when-you-give-a-car-to-its-new-owner-through-our-server). | The locked copy: until the new owner's phone has saved the car, or you cancel. All of it: within 7 days, or sooner if the install that sent it is deleted. If the new owner deletes their install first, its id stays in this row until then. |
| If you sign in: your account and the encrypted copy of your cars and Otto's notes | To keep them the same on all your phones. See [what our server keeps for your account](#what-our-server-keeps-for-your-account). | Until you use **Delete my account**. |
| A copy of our database, made each night. It holds everything that our server keeps, except the request logs, and it is encrypted. | To bring the data back after a fault or a mistake. | 7 days. What you delete, or what expires, is gone from every copy within 8 days. |
| NHTSA's recalls and complaint counts for each make, model, and year that any install asked about. The counts hold no complaint text, VIN, place, or name. | To answer the next lookup of the same car without asking NHTSA again. These records are not linked to any install. | Refreshed after 7 days. Kept until replaced. |

Unless you sign in, the install id is not linked to your name or to a Google or Apple account. If you sign in, our server links the install, and what it keeps for that install, to [your account](#your-account-if-you-sign-in). The server never receives the audio or photos of a call. A deeper look passes on what was said, and our server does not keep it. The server keeps what was said only as a [call transcript](#call-transcripts-and-help-improve-otto), when **Help improve Otto** is on, and in an [issue report](#issue-reports-you-send-to-our-server-and-github) that you send. It does not log the call text or notes that earlier versions of the app sent through it to Gemini, or the car's facts, the question, what was said, or the answer of a deeper look.

**Delete my data** in Settings deletes your install, with all of its voice turns, deeper looks, issue reports, call transcripts, diagnostic logs, and repair cases, and the result of its app check, in one step. Request logs are not part of that deletion. See [Delete my data](#delete-my-data).

## Call transcripts and "Help improve Otto"

Otto keeps the text of your calls and no audio. You see your calls in **Past calls**.

Transcripts may be used to train and improve Otto. This use is on by default. You can turn it off with the **Help improve Otto** switch in **Settings**.

When the switch is on, Otto sends the text of each call to our server after the call ends. It sends what you said and what Otto said, with when each line was said; a note where you sent a photo, without the photo; the names of the tools Otto used; when the call started and how long it lasted; the app's version and platform; the call's log; the car at the start of the call; and what each tool answered Otto. The call's log holds how long each step of each turn took, which speech and language services answered, each tool Otto used with what it was asked, and any errors, so our team can check the quality and speed of Otto's answers. The car holds its year, make, model, engine size, fuel, and the trouble codes from its latest scan. A tool's answer is what Otto read from the car or from your garage, such as the codes, the freeze frame, live readings, the maintenance log, or the details you saved, so our team can replay the call on the same car to test whether a change makes Otto's answers better or worse. It sends no audio, no photo, no location, no VIN, and no name you gave the car. The lines are sent as they were spoken, so a line may hold a VIN that was said aloud. If a line, a log line, or a tool's answer looks like it holds a VIN, our server drops it and keeps the rest. If the car's make, model, or codes look like they hold a VIN, our server refuses the whole call.

- Otto decides when each call ends. It sends a call only if the switch was on both when the call started and when it ended. A call made while the switch was off is never sent, even if you turn the switch on later.
- Turning the switch off stops sending at once. If our server had already received a call that was being sent, it may keep that call; deleting the call in **Past calls** deletes it there too. Turning the switch off does not delete transcripts already sent. A call made while the switch was on that is not sent yet waits, and is sent only if you turn the switch back on.
- Otto sends in the background while it is running. If the phone is offline or our server fails, Otto logs the failure and tries again, waiting longer each time, up to 30 minutes. A call still waiting when Otto closes is sent the next time Otto runs.
- Our server keeps each transcript for 1 year from when it was sent or from when the call started, whichever is earlier. A daily job deletes older ones.
- Our team reads the transcripts on our server, through a private route that only an admin key opens. Only Otto's developer holds that key. To test a new version of Otto on a call, the developer may copy it to their own computer, for at most 7 days. A test that we write from a call is reworded to leave out names, places, and other personal details. It keeps the car and its readings, and it stays after the call is deleted.
- **Delete my uploaded transcripts** in **Settings** deletes every transcript and every diagnostic log that this phone sent, and keeps your past calls on the phone. Calls on the phone that were not sent yet are then never sent. Your **Help improve Otto** choice stays. If the phone is offline, Otto tells you so and deletes the transcripts and diagnostic logs on our server the next time the phone is online and Otto is running, before it sends any new call.
- Deleting one call, or all calls, in **Past calls** also deletes the copy on our server. If the phone is offline or Otto cannot reach the server, Otto deletes the call on the phone at once and deletes the copy on our server the next time the phone is online and Otto is running. Otto sends that delete before it sends any new call.
- If Otto made a diagnosis from a call, its [repair case](#repair-cases) can point to the call's text, so that our team can check Otto's guess.
- **Delete my data** deletes them with your install.
- The iPhone app has the same switch, on by default, sends the same transcripts, and has the same **Delete my uploaded transcripts** button.

### Call ratings

If you rate a call while **Help improve Otto** is on, we keep your rating too. The rating is thumbs up, or thumbs down with the reason you picked: Otto misheard you, the wrong diagnosis, too slow, or something else. It holds no words of yours.

- Otto sends the rating after the call's text, and our server keeps it with that text. If the text of a call was not sent, its rating is not sent either.
- If the switch is off when you rate a call, Otto never sends that rating, even if you turn the switch on later. A rating that is not sent yet when you turn the switch off waits, and is sent only if you turn the switch back on. A rating from before this version of Otto is never sent.
- Our server deletes the rating when it deletes the call's text: after 1 year, when you delete the call in **Past calls**, with **Delete my uploaded transcripts**, or with **Delete my data**.
- The iPhone app sends the same ratings.

### Repair cases

When **Help improve Otto** is on, Otto sends our server a repair case for each diagnosis. A case holds your car's year, make, model, engine, fuel, transmission, and rounded mileage; its trouble codes and freeze frame; engine readings from around the diagnosis and after the repair; the outside temperature and air pressure, if your car reports them; the symptoms you described, as short categories; what Otto thought was wrong; the repair you logged and what it cost, if you said; and whether it worked. A case holds no VIN, no name, no location, and no recording. It can point to the text of the call that it came from. We keep it for 1 year. **Delete my data** deletes it sooner.

A repair case is our server's copy of one of Otto's diagnoses. See [what Otto keeps on your phone](#what-otto-keeps-on-your-phone). Otto sends it when he makes the diagnosis, and again when a repair is done, when you say whether it worked, and when a scan shows that it worked or did not. It also sends the case again when a later scan or a change to the maintenance log makes us more or less sure of the result. Each new copy replaces the last one. Our team uses repair cases to measure how often each version of Otto was right with his first guess and his first three guesses, to find out why a guess was wrong, and to learn what the car read before and after the repair.

- **The car and the problem.** The mileage is the car's mileage at the diagnosis, rounded to 5,000 miles. A symptom is a type of problem, such as a leak, a smell, or a noise, and never your own words. What Otto thought was wrong is a list of kinds of repair, in his order.
- **The repair.** The case holds the kind of repair and its cost. It also holds whether a scan or your own answer showed that it worked, how many whole days passed from the repair to that result, and which codes came back. It does not hold who did the repair, your notes, or any other repair.
- **The readings.** Engine readings are a summary of one drive before the diagnosis and one after the repair, such as coolant temperature, fuel trims, and voltage. The summary holds the lowest, middle, and highest value of each reading and how many values it covers. Otto never sends the drive recording. The summary leaves out vehicle speed. A freeze frame can hold the speed that the car saved with its trouble code.
- **The call behind it.** The case says which version of Otto made the diagnosis. If Otto also sent the text of that call, the case points to that text on our server. Our team uses it to check the guess, and to test new versions of Otto on the same call. The case itself still holds no words from the call. When the call's text is deleted, by you or after 1 year, the case stays and no longer points to it. A diagnosis from an earlier version of Otto names no version and points to no call.
- **No dates.** The case holds no date of the diagnosis, the repair, a scan, or a drive. The call's text says when the call was. Our server notes when it received the case. The case also holds the app's version and the platform.
- **Counts for other owners.** Otto may tell another owner how often a repair fixed the same problem on similar cars, such as "8 of 10 times it was the coil". He gives only counts, and only when they come from at least 5 owners. Our server does not know who you are, so it counts each copy of the app as one owner. Otto never says whose cars they were, and he never describes one case. Only cases that our server first got on December 24, 2026 (UTC) or later count. To keep your cases out, turn **Help improve Otto** off. **Delete my data** deletes the cases that our server already has.
- How sure we are of the result is one of four grades: gold, silver, bronze, or set aside. Otto works it out on your phone from the scans, your answer, and whether other repairs were logged around the same time. The case holds the grade, not the other repairs or their dates.
- The case of a diagnosis that Otto made before this version holds no mileage, cost, transmission, freeze frame, outside temperature, air pressure, or readings.
- Otto decides whether to send each change right after it happens. If the switch is off then, Otto never sends that change or any later change to the same diagnosis, even if you turn the switch on later. If you are signed in on more than one phone, only the phone whose call made the diagnosis sends its case, and the switch on that phone decides. That also holds for a repair or an answer that you give on another phone.
- A diagnosis that an earlier version of Otto made is sent only if it changes after you update.
- Turning the switch off stops sending at once. A case that is not sent yet waits, and is sent only if you turn the switch back on.
- If the phone is offline or our server fails, Otto tries again, waiting longer each time, up to 30 minutes, and the next time Otto runs. A retry carries the same random id, so our server keeps one copy.
- Our server keeps each repair case for 1 year from when it was last sent. A daily job deletes older ones. Our team reads them through the same private route, with the same admin key, as the transcripts. The route does not show which install sent a case. The text of a call does. The developer may copy cases to their own computer, for at most 7 days.
- **Delete my data** deletes them with your install. If the phone part of **Delete my data** fails, Otto marks every diagnosis so that it is never sent again.
- Deleting a car, a diagnosis's repair entry, or a call on the phone does not delete a repair case that our server already holds. Deleting the call deletes its text, and the case then points to no call. **Delete my uploaded transcripts** does not delete repair cases either. To delete them, use **Delete my data**.
- The iPhone app has the same switch and sends the same repair cases.

### Diagnostic logs

While the switch is on, Otto also sends its diagnostic log to our server, so our team can find problems with adapters and Bluetooth connections, such as an adapter that drops and does not reconnect, without asking you to share a log.

- A line holds one technical event and when it happened. The events are Bluetooth searches and connections, with your adapter's name and Bluetooth address on Android or the identifier iOS gives it on an iPhone; the commands Otto sends the adapter and the adapter's replies; scan, live reading, and drive watch events; garage saves; when and why Android closed Otto; and errors.
- Otto hides the adapter's replies that hold your VIN, your odometer, or the distance since the codes were cleared. Otto also masks the last 6 characters of any word that looks like a VIN. If a line still looks like it holds a VIN, our server drops it and keeps the rest.
- The log holds no location, no audio, no words of your calls, no names you gave your cars, and no photos. The lines from calls go with the call transcript instead.
- A search for your adapter also sees other Bluetooth devices around you. Otto sends how many it saw. Their names and addresses stay in the debug log on your phone.
- Otto keeps at most the newest 1,500 lines in memory, and cuts each line to 300 characters. It sends them about every 30 minutes, or sooner when you leave the app. Lines that were not sent yet are lost when Otto closes, unless Otto crashed.
- When Otto crashes, it saves the lines not sent yet with the crash's stack trace, which names the code that failed, to a file on the phone. The next time Otto opens, it sends them as one batch and deletes the file. The trace holds no words of your calls and no location. Otto keeps no crash file while the switch is off.
- Otto collects no lines while the switch is off. Turning the switch off deletes the lines that are not sent yet. It does not delete logs already sent.
- If the phone is offline or our server fails, Otto sends the same batch again later, waiting longer each time, up to 30 minutes. A retry carries the same random id, so our server keeps one copy. Our server takes at most 60 batches from each install a day.
- Our server keeps each batch for 90 days from when it was sent. A daily job deletes older ones. Our team reads them through the same private route, with the same admin key, as the transcripts.
- **Delete my uploaded transcripts** deletes them, and so does **Delete my data**.
- The iPhone app has the same switch and sends the same kind of log.

### Crash reports

While the switch is on, Otto also sends a report to Firebase Crashlytics, Google's crash reporting service, when the app crashes, so our team can find and fix the crash. Google processes the reports for us and does not use them for ads.

- A report holds the stack trace, which names the code that failed, the app's version, the phone's model, its Android or iOS version, free memory and storage, whether the app was in front, and two random ids that Firebase makes for this install: a Crashlytics installation id and a Firebase installation id. Our team uses them to count how many installs a crash hits.
- A report holds no words of your calls, no VIN, no names you gave your cars, no location, no photos, and no audio. Otto adds nothing of its own to a report, and it is not linked to your install id on our server.
- Otto sends a crash report the next time it opens after the crash. While the switch is off, Otto sends no crash reports and deletes any report it kept on the phone.
- Crashlytics keeps crash reports and their ids for 90 days, then Google starts deleting them. **Delete my data** and **Delete my uploaded transcripts** do not reach them, because the reports are not linked to your install id.
- The iPhone app has the same switch and sends the same kind of report.

Issue reports are separate from this switch. See [issue reports](#issue-reports-you-send-to-our-server-and-github).


## Otto's memory

Unless you [sign in](#your-account-if-you-sign-in), Otto's memory is on your phone only. On Android it is not backed up and does not move to a new phone. On an iPhone, Otto asks iOS to leave it out of iCloud and computer backups. See [backup and a new phone](#backup-and-a-new-phone), and for an iPhone, [the iPhone app](#the-iphone-app).

- **Memory**, in **Settings** (older versions call it **What Otto remembers**), lists your profile and every fact, open issue, and call note that Otto keeps, and each call whose notes could not be taken. You can also type your profile and short facts there yourself. Otto keeps those the same way and uses them in your calls. Tap the delete icon beside one to forget it. **Forget everything** forgets them all. Otto then never takes notes again from the calls you already made. You can also ask Otto on a call to forget a note or all of them, or to delete past calls.
- **Call memory**, in **Settings**, is on for a new install. When it is off, Otto takes no notes from new calls, sends no call to be remembered, and uses no notes in a call. Turning it off deletes nothing: what Otto already keeps stays listed in **Memory** until you forget it there. A call made while the switch was on whose notes are not taken yet is dropped: Otto never takes notes from it, even if you turn the switch back on.
- Otto remembers only calls made after the update that added memory. It never takes notes from older calls.

## Your account, if you sign in

Sign-in is not switched on yet. As of December 22, 2026, nobody can sign in, and our server holds no accounts. This section describes what happens once sign-in is on. We will change this paragraph and the effective date when it is.

Signing in is optional, and you do it in **Settings**. It keeps your name, your cars, and Otto's notes the same on every phone where you sign in. On Android you sign in with Google. On an iPhone you sign in with Apple or Google.

### When you sign in

Google or Apple shows its own sign-in window, and learns that you signed in to Otto. It gives the app a signed answer, which the app sends to our server.

- **From Google**, the answer holds Google's id for you, and can hold your name, email address, and the address of your profile picture. The app can use your first name if you have not given Otto one.
- **From Apple**, the answer holds Apple's id for you, and can hold an email address. Otto asks Apple only for your name. Apple gives it once, to the app. Apple also gives a one-time code. Our server sends that code back to Apple and gets a token that lets it end your sign-in later.

Our server checks the answer and keeps only what the next table lists. It keeps no email address and no picture. Google's privacy policy is at <https://policies.google.com/privacy>, and Apple's is at <https://www.apple.com/legal/privacy/>.

### What our server keeps for your account

| What | Why | How long |
| --- | --- | --- |
| Whether you use Google or Apple, its id for you, your name, if you gave one, and which installs are signed in | To know you again when you sign in on another phone. | Until you use **Delete my account**. |
| If you sign in with Apple, the token from Apple, encrypted | To tell Apple to end your sign-in when you delete your account. | Until you use **Delete my account** and Apple confirms. |
| An encrypted copy of your garage: each car, its name, its VIN, what you told Otto about it, its build sheet, its mileage, scans, code clears, maintenance log, and Otto's diagnoses | To keep them the same on all your phones. | Until you delete them on a signed-in phone, or use **Delete my account**. |
| An encrypted copy of Otto's notes from your calls: your profile, the facts, the open issues, and the note of each call | To keep them the same on all your phones. | Until you delete them on a signed-in phone, Otto's own limits remove them, or you use **Delete my account**. |
| The key to those two copies, itself encrypted with a secret that is not in the database | To hand it to your phones when they are signed in. | Until you use **Delete my account**. |

- Your phone encrypts each piece before it sends it. Without the key, our server sees only how many pieces there are, their sizes, and when each one changed.
- Our server holds the key, so we could open the copy. Otto's server never does so on its own, and our team does not read it. We hold the key so that a new phone needs only your sign-in, and no recovery code.
- When you delete a piece, our server keeps an empty marker with no content, so that your other phones delete it too. The marker goes with your account.
- When you tell Otto to forget something, the encrypted copy keeps for a year a record of which item it was and when you did so, but not its words. This stops another phone from learning it again from an old call.
- These stay on each phone and are never part of the copy: past calls, drive recordings, car photos, your adapters, and your settings.
- The copy does not change what **Help improve Otto** sends. We do not use the copy to train or improve Otto.
- We do not delete an account that you stop using. It stays until you delete it.

### Sign out

**Sign out** first sends changes that are still waiting, for at most 10 seconds. Then our server unlinks this phone from your account. Your cars and Otto's notes stay on the phone, and the account keeps its copy.

If somebody signs in to a different account on the same phone, Otto asks before it adds the phone's cars and notes to that account.

### Delete my account

To delete your Otto account in the app, open **Settings**, tap **Delete my account**, and confirm.

If you cannot use the app, email kevinmyo@gmail.com with the subject "Delete my Otto account". You do not need to install Otto again. Say whether you signed in with Google or Apple, the name you gave Otto, and roughly when you signed in. We keep no email address, so we may ask you a question to find your account and make sure that it is yours.

Our server deletes these in one step:

- your account, your name, and the provider's id for you,
- the encrypted copies of your cars and Otto's notes, and their key,
- everything that our server keeps about each phone that is signed in to the account, as step 1 of [Delete my data](#delete-my-data) lists.

Then these follow:

- **Apple.** If you signed in with Apple, our server tells Apple at once to end your sign-in to Otto. If Apple does not answer, our server keeps only the encrypted token and the time, and tries again each day until Apple confirms.
- **GitHub.** Our server deletes the GitHub issues of your issue reports, as [issue reports](#issue-reports-you-send-to-our-server-and-github) says.
- **Nightly copies.** What you deleted is gone from every copy of our database within 8 days.

These stay:

- What is on your phones. Each phone keeps its cars, calls, and notes, and shows as signed out. Use **Delete my data** on a phone to delete them there.
- What our server keeps about a phone that you had signed out before. Use **Delete my data** on that phone.
- What [Delete my data](#delete-my-data) lists as not deleted, other than the account itself.
- If you signed in with Google, Otto can stay in your Google Account's list of connected apps. You can remove it there, at <https://myaccount.google.com/connections>.

## How long Otto keeps your data

- **Call transcripts.** Otto deletes each call once it is 1 year old. The deletion runs the next time you open the app or a call ends.
- **Otto's notes.** Otto keeps at most 30 facts about you, and for each car at most 15 facts and 5 open issues. Past that, the oldest of that kind goes. An open issue that no call mentions for 90 days is closed, and a closed issue goes 30 days after it closed. Each fact or issue goes 1 year after the newest call it came from, and each call note goes 1 year after its call. These deletions run the next time Otto changes its notes.
- **Scans and drive recordings.** Otto keeps every scan and every drive's recording on your phone until you delete the car or use **Delete my data**. Otto used to delete a recording after 30 days, and to keep only a car's newest 200 scans.
- **Uploaded call transcripts.** Our server deletes each one, with its rating, after 1 year. In **Settings**, tap **Delete my uploaded transcripts** to delete them sooner.
- **Repair cases.** Our server deletes each one after 1 year. **Delete my data** deletes them sooner.
- **Uploaded diagnostic logs.** Our server deletes each batch after 90 days. **Delete my uploaded transcripts** and **Delete my data** delete them sooner.
- **A car you give to its new owner.** Our server deletes the locked copy once the new owner's phone has saved it, when you cancel the link, or within 7 days.
- **3D cars.** Modal deletes your photos when the build ends, or after about 1 day if it never ends, and the finished car once your phone has it, or after 7 days. The photos and the 3D car on your phone stay until you delete the car or use **Delete my data**.
- **Crash reports.** Firebase Crashlytics keeps each one for 90 days. See [crash reports](#crash-reports).
- **Your request to join the test.** We delete what you sent through the website's form when the test ends, after 1 year at the latest, or sooner if you email us and ask.
- **One call.** Open the call and tap **Delete this call**. This also deletes the copy on our server, the call's note, and each fact or issue that Otto learned only from that call. Deleting a call also undoes what it changed, when another call still on your phone gave the fact or issue its earlier form: a fact or issue that the call reworded goes back to its earlier words, and an issue that the call closed opens again. A fact or issue that another call also learned, changed, or mentioned stays until every call it came from is deleted.
- **All calls.** In **Past calls**, tap **Delete all calls**. This also deletes the damaged-history copy, if there is one, the copies on our server, and all of Otto's notes with their damaged copy.
- **A car.** Deleting a car deletes its scans, drive recordings, code history, maintenance log, and diagnoses too, and what Otto remembers about that car.
- **Otto's notes.** Use **Memory**. See [Otto's memory](#ottos-memory).
- **Everything on the phone.** Uninstalling Otto, or clearing its storage in Android settings, deletes everything that Otto stores on the phone.
- **Your data on the server and the phone.** In **Settings**, tap **Delete my data**. See below.

## Delete my data

**Delete my data** is in **Settings**. It asks first. Then it works in this order, so that the server never keeps data that you think is gone:

1. Our server deletes your install: the install id, the token fingerprint, every voice turn, every deeper look, all of your issue reports and, within a day, their GitHub issues, every call transcript, every diagnostic log, every repair case, every car waiting for a new owner, the record of every 3D car you made, the result of the app check, and the count of recall lookups.
2. Otto deletes from your phone: your garage, with your cars, their scans, code history, maintenance logs, and diagnoses, and your adapters; the adapter that Otto reconnects to; your past calls; Otto's notes from your calls, with the record of which calls were sent to be remembered; the damaged-file copies; the photos from your walks around a car, and your 3D cars; a camera photo left behind; a crash report not sent yet; and the debug log, with the copy made when you shared it. On Android 13 and later, Otto also tells Android to stop watching for your adapter. Otto first disconnects from your adapter and waits for any scan to finish, and stops any call being sent to be remembered, so that nothing writes your data back.
3. Otto forgets its install token and registers as a new install. The new install id has no link to the old one. If Otto cannot clear the token, it says so. The server no longer accepts that token.

If Otto cannot reach the server, the server fails, or Otto cannot read its install token, nothing is deleted, and Otto tells you so. If the phone holds no install token, Otto deletes only what is on the phone and does not claim to have deleted anything on the server, even when part of the phone step fails. If you are on a call, Otto asks you to hang up first. If the server step worked but Otto could not delete everything on the phone, Otto says so, and **Try again** finishes the job.

Delete my data keeps your appearance setting, your **Help improve Otto** choice, so that it never turns training use back on, and your **Call memory** choice.

It does not delete:

- Your account, if you signed in, with its encrypted copy of your cars and Otto's notes. Signing in again brings them back to the phone. [**Delete my account**](#delete-my-account) deletes them. If you used **Delete my data** first, sign in again and tap **Delete my account**.
- Our server's request logs. They hold no IP address, and Amazon Lightsail deletes them after at most 4 days.
- The nightly copies of our database. What you deleted is gone from every copy within 8 days.
- A backup that Android already made in your Google account. Android replaces it the next time it backs up Otto. If you reinstall Otto before then, Android restores your garage from the old backup.
- A debug log that you already shared with someone.
- What Cartesia, Anthropic, Amazon, and Google received during or after your calls, which their own terms cover. See [what leaves your phone](#what-leaves-your-phone).
- A VIN that Otto already sent to NHTSA.
- Photos of a 3D car that is still being built at Modal. They are deleted when the build ends, or after about 1 day, and the finished car after 7 days.
- A car's history that a new owner already took.

## Backup and a new phone

Android can back up app data to your Google account and copy it to a new phone. Otto lets Android back up your garage, with your cars and their scans, the photo you chose for each car, your adapters, and your settings. Otto keeps your call transcripts, its notes from your calls, its drive recordings, the photos from your walks around a car, your 3D cars, and the debug log out of both the backup and the transfer to a new phone. A call or a note that you deleted, or that expired, never comes back. So a new phone starts with no notes, even when you restore your garage, unless you [sign in](#your-account-if-you-sign-in) on it. The debug log, which can hold your adapter's Bluetooth address, never leaves the phone this way.

The iPhone backs up your garage, with your cars, their scans, and their maintenance logs, the photo you chose for each car, and your adapters, in iCloud and computer backups. See [the iPhone app](#the-iphone-app) for what it leaves out.

Your install token is backed up only in encrypted form. The key stays on the old phone, so the new phone registers as a new install.

## The iPhone app

The iPhone app calls Otto through the same services as the Android app, and keeps your garage, your calls, and Otto's notes on your phone in the same way. It does less today, so it keeps and sends less.

### What the iPhone app keeps on your phone

Otto keeps these in its Application Support folder, which other apps cannot read.

| What | What it holds |
| --- | --- |
| Past calls | The text of each call: what you said or typed, what Otto said, when each line was said, and a note where you sent a photo. Each call also records when it started, how long it lasted, the car it was about, and which version of Otto took it. If you rate a call, it also keeps your rating: thumbs up, thumbs down with the reason you picked, or that you closed the question. When **Help improve Otto** is on, Otto sends a thumbs up or a thumbs down, with its reason, as on Android. See [call ratings](#call-ratings). |
| Otto's notes from your calls | Your profile, short facts about you, and a one-line note for each call, with the calls each note came from, and facts and open issues about each car in your garage, as on Android. |
| Your garage | The name you asked Otto to call you, as on Android. Your cars, with the names you give them and their VINs, their scans: trouble codes, monitor readiness, and the odometer, outside temperature, and air pressure the car reports, each car's maintenance log, and Otto's diagnoses, as on Android. |
| Car photos | A photo you choose for a car in your garage. Otto never sends it anywhere, but your iPhone's iCloud and computer backups copy it, and it can show your license plate or your home. It is deleted with its car and by **Delete my data**. |
| Photos from a walk around your car, and 3D cars | As on Android. |
| Your adapters | For each adapter: the identifier iOS gives it, its name, the identity text it reports, and how it answered Otto's set-up commands. Otto also remembers which adapter you connected last, so it can reconnect when that adapter is in range, also while Otto is off screen. iOS hides an adapter's Bluetooth address, so the iPhone app never sees it. |
| Damaged-file copies | If Otto finds your call history or its notes damaged, it keeps one copy of each and deletes it after 30 days. |

Your garage, the photos you chose for your cars, and your adapters are part of your iPhone backup, as Android backs them up. Otto asks iOS to leave the folders that hold your past calls, its notes, its drive recordings, the photos from your walks around a car, and your 3D cars out of iCloud and computer backups, so a restore should not bring back a call or a note that you deleted, or that expired. Apple describes this request as guidance to iOS, not a guarantee. Apple does not say whether moving straight from your old iPhone to a new one, with Quick Start's transfer from iPhone, also leaves them out. Until we check it, assume that a direct transfer may copy your past calls and Otto's notes to the new iPhone. See [our notes on iPhone backup and transfer](notes/ios-backup-and-transfer.md).

Otto keeps your **Call memory** and **Help improve Otto** choices, and your answer to the consent screen before your first call, in the app's settings on the iPhone. Like other app settings, it is part of your iPhone backup.

Otto keeps its install token in the iPhone's keychain, marked to stay on this device. A backup restored to another iPhone does not bring the token, so that iPhone registers as a new install. A backup restored to the same iPhone brings the token back. Apple does not say whether a direct transfer with Quick Start copies the token, and an Apple engineer has said that keychain items do move that way. So a new iPhone set up by a direct transfer may keep the old iPhone's install token. iOS can keep a keychain item after the app is deleted, so the token may stay on the iPhone after you delete Otto.

The iPhone app keeps the same debug log as Android, at most about 3 MB, and asks iOS to leave it out of backups. When you share the log, or a car history or a scan as a file, Otto writes a copy to its temporary folder. **Delete my data** deletes the log and all of these copies. A photo that you send in a call stays in memory only until the call ends. A camera photo is never saved as a file, and a photo you choose from your library is read, not copied or changed. Otto shrinks each photo and saves it again as a new JPEG before sending it, which is meant to drop its metadata, such as where it was taken.

### What the iPhone app sends

- Before a call, the app registers with our server for an install token, as the Android app does.
- Before the first call, the app asks your permission, as in [during a call](#during-a-call-from-your-phone-to-cartesia-anthropic-and-amazon-bedrock). Until you agree, it sends nothing to Cartesia, Anthropic, or Amazon Bedrock.
- During a call, the sound from your microphone goes to Cartesia, and your words and Otto's earlier replies go to Anthropic, or to Amazon Bedrock as the backup, straight from your phone, as in [during a call](#during-a-call-from-your-phone-to-cartesia-anthropic-and-amazon-bedrock). Otto's replies go to Cartesia to be spoken. The iPhone app sends the name you asked Otto to call you and your selected car's facts, scans, maintenance log, and live readings, as the Android app does. Photos that you send in a call, from the camera or from your library, go the same way as your words, as on Android.
- When **Call memory** is on, a call also sends some of Otto's notes from earlier calls, and after the call its text goes to Amazon Bedrock once more to pick notes, as in [after a call](#after-a-call-to-remember-it-from-your-phone-to-amazon-bedrock). Those notes can name the car the call was about.
- When **Help improve Otto** is on, the app sends the text of each call to our server after it ends, as in [call transcripts](#call-transcripts-and-help-improve-otto), your rating of a call, as in [call ratings](#call-ratings), a repair case for each diagnosis, as in [repair cases](#repair-cases), its diagnostic log, as in [diagnostic logs](#diagnostic-logs), and a report to Firebase Crashlytics when it crashes, as in [crash reports](#crash-reports). It is on by default, and the switch is in **Settings**.
- When you share a car's history as a PDF, the app sends our server a fingerprint of the file, as in [when you share a car's history](#when-you-share-a-cars-history-to-our-server).
- When you make a 3D car, the app sends the photos to Modal, as in [when you make a 3D car](#when-you-make-a-3d-car-from-your-phone-to-modal).
- When you give a car to its new owner, the app sends our server a locked copy that our server cannot open, as in [when you give a car to its new owner](#when-you-give-a-car-to-its-new-owner-through-our-server).
- During a call, and when you open **Recalls and complaints**, Otto looks up recalls and owner complaint counts for your car through our server, with only its make, model, and year, as in [recall lookups](#recall-lookups-through-our-server-to-the-us-government).
- When **Recall alerts** is on, the app sends our server a push token, your time zone, and each garage car's year, make, and model, and Apple's push service delivers recall notifications through Firebase, as in [recall alerts](#recall-alerts-from-your-phone-to-our-server-and-firebase).
- When the home screen opens, the app gets ready for your next call, as in [when you open the home screen](#when-you-open-the-home-screen-to-our-server-and-anthropic).
- When the home screen opens, and when the app asks our server for the keys of a call, it may ask Apple to certify that it is the real Otto app, as in [checking that the app is real](#checking-that-the-app-is-real-with-google-or-apple).

- If you sign in, with Apple or Google, the app sends the encrypted copy of your cars and Otto's notes to our server, as in [your account](#your-account-if-you-sign-in).

The iPhone app also sends deeper looks and issue reports, as the Android app does. For an iPhone install, our server keeps what [what our server keeps](#what-our-server-keeps) describes. Like the Android app, it sends a car's VIN straight to NHTSA's vPIC service, not through our server.

### What you can do on an iPhone

- **Past calls**, on the home screen, lists your calls. Open a call and tap the delete icon to delete it, or tap **Delete all calls**. Each asks first. Deleting a call also deletes its note and each fact Otto learned only from that call, and **Delete all calls** deletes all of Otto's notes, as on Android. Deleting a call also deletes its copy on our server, if **Help improve Otto** sent one.
- **Help improve Otto**, in **Settings**, turns transcript, rating, repair case, and diagnostic log uploads on or off. **Delete my uploaded transcripts**, under it, deletes the transcripts and diagnostic logs this iPhone sent to our server. Past calls on the phone stay.
- **Memory** and **Call memory**, in **Settings**, work as on Android. See [Otto's memory](#ottos-memory).
- Otto deletes each call once it is 1 year old, and expires its notes, as on Android. See [how long Otto keeps your data](#how-long-otto-keeps-your-data).
- Deleting the app deletes the files that Otto keeps on the iPhone.
- **Delete my data**, in **Settings**, deletes what our server keeps about this iPhone, then what Otto keeps on it, as on Android. See [Delete my data](#delete-my-data). A backup that iCloud or your computer already made keeps your garage until the next backup replaces it.
- **Sign out** and **Delete my account**, in **Settings**, work as on Android. See [your account](#your-account-if-you-sign-in).
- **Share debug log**, on the OBD adapter screen, opens the iPhone's share menu with the log. Otto never sends the file on its own.

The iPhone app asks for four permissions:

- The microphone, so that Otto can hear you during a call. Without it, a call works as typed chat only.
- Bluetooth, to find and connect to your OBD2 adapter, also while Otto is off screen. iOS asks at your first scan. Otto never uses Bluetooth to find your location.
- Notifications, to show you car alerts, such as a new trouble code or an engine running hot, and recall alerts. iOS asks when you look for an adapter or add a car. Your iPhone makes the car alerts itself, so they do not go through our server.
- The camera, to take photos of your car, for its picture or its 3D model, or one to show Otto during a call. iOS asks the first time you open the camera. It also takes the photo of a VIN or a build sheet. Choosing a photo from your library needs no permission, because iOS shows its own picker.

## Permissions

These are the Android app's permissions. For the iPhone, see [the iPhone app](#the-iphone-app).

| Permission | Why Otto asks |
| --- | --- |
| Nearby devices (Bluetooth scan and connect), Android 12 and later | To find and connect to your OBD2 adapter. Otto declares that it never uses the Bluetooth scan to find your location. |
| Companion device, Android 13 and later | So that Android tells Otto when your adapter is in range again, and Otto reconnects without being opened. Android asks you when you pick the adapter. It stops watching for the adapter when you disconnect it, pick another one, or use **Delete my data**. |
| Location, Android 11 and earlier | Android 11 and earlier let an app find Bluetooth devices only with location permission. Otto asks for it only on those versions, checks only whether location is switched on, and never reads where you are. |
| Microphone | So that Otto can hear you during a call. Without it, a call works as typed chat only. |
| Camera | To take photos of your car, for its picture or its 3D model, or one to show Otto during a call. Android asks the first time you take one. Choosing a photo from your gallery needs no permission. |
| Notifications, Android 13 and later | To show a notification while a call is on or Otto is connected to your car, and to show recall alerts. |
| Foreground service | To keep a call and the adapter link running when you leave the app. A foreground service is work that Android lets an app keep doing in the background while it shows a notification. |
| Keep the phone awake | To keep reading your car on a drive while the screen is off, and to notice when you start it, so that a warning comes on time. Otto lets the phone sleep again at most 15 minutes after the car stops answering. Android does not ask you for it. |
| Internet | To reach our server and the NHTSA VIN service. |

## What Otto does not do

- It does not require you to sign in.
- It does not record or keep audio.
- It does not read your location.
- It does not sell your data or show ads.
- It contains no advertising code. Two parts of it report to Google: Firebase Crashlytics, which sends crash reports only while **Help improve Otto** is on, and, on Android only, [the photo reader](#reading-a-vin-or-a-build-sheet-from-a-photo), which sends usage data.

## Children

Otto is meant for adults, 18 and older. We do not knowingly collect data from anyone younger. If you think a child has used Otto, email us and we will help delete the data.

## Your choices and rights

- You can see every call transcript in **Past calls** and delete one call or all calls.
- You can see every note Otto keeps from your calls in **Memory**, forget any of them, and turn memory off with **Call memory**.
- You can turn off training use, and keep new repair cases out of the counts for other owners, with **Help improve Otto**.
- You can delete the call transcripts and diagnostic logs that Otto sent to our server with **Delete my uploaded transcripts** in **Settings**.
- You can delete your data on our server and on the phone with **Delete my data** in **Settings**.
- If you signed in, you can delete your account, and what our server keeps about every phone signed in to it, with [**Delete my account**](#delete-my-account).
- You can delete everything on the phone by uninstalling Otto. Uninstalling does not delete your data on our server, so use **Delete my data** first.
- If you uninstalled Otto without **Delete my data**, email us. The app does not show its install id, so we may not be able to tell which records were yours. Tell us roughly when you used Otto, and we will do what we can.
- You can email us to ask what we keep about you or to delete it. Depending on where you live, the law may give you more rights, such as the right to complain to a data protection regulator.

## If you are in Singapore

The test is open to adults in Singapore. Singapore's Personal Data Protection Act (PDPA) covers the personal data of people there, wherever the organization that handles it is.

- **Your data leaves Singapore.** Our server is in the United States, and so are the companies that run Otto's voice, answers, and crash reports. Some of them may also use computers in other countries. The sections above name each company, what it gets, and why. The United States has no single law like the PDPA, so the protection there comes from each company's terms, from what we send and leave out, and from the steps in [security](#security).
- **You can say no, or change your mind.** If you do not agree to this, tap **Not now** on the screen before your first call, and do not send the website's form. Turn off **Help improve Otto** in **Settings** to stop sending us your calls' text, repair cases, and logs. It is on until you turn it off. To withdraw your consent later, use **Delete my data**, or email us. Otto cannot take a call without the companies that run his voice and answers.
- **You can see and correct it.** Email us to ask what we hold about you, how we used it or shared it in the past year, or to correct it.
- **Who to ask.** Otto's developer answers for how Otto handles personal data. The email address is under [contact](#contact). If our answer does not settle it, you can complain to Singapore's [Personal Data Protection Commission](https://www.pdpc.gov.sg/).

## Security

The app reaches our server and Modal only over HTTPS. Our server keeps only a fingerprint of each install token. The install token on the phone is encrypted with a key in the phone's secure key store. Our database is encrypted at rest. The copy of your cars and Otto's notes that a signed-in phone sends is encrypted before it leaves the phone. Our server holds the key, so this protects the copy if someone gets only the database. It does not hide the copy from us.

## Changes to this policy

We will post each change here and update the effective date. For a change to how we use data you already gave us, we will also say so in the app's release notes on Google Play.

## Contact

Email: kevinmyo@gmail.com
