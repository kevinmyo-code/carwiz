# Google Play store listing

This page holds the text and the graphics of Otto's Google Play store listing, so that a session can fill in Play Console from the repository. Kevin approves each change before it goes into Play Console. The listing first went to Google for review on 2026-12-21. Kevin approved the Anthropic line and new images from the redesigned app on 2026-12-23, and both go live after the next release. Testers in a closed test see the listing, and the public sees it only after production access.

## App details

| Field | Value |
| --- | --- |
| App name | Otto's Car Diagnostics |
| Category | Auto & Vehicles |
| Tags | Car maintenance, Vehicle diagnostics |
| Contact email | Kevin's developer account email, set in Play Console |

Kevin picked the app name on 2026-12-21. Only the store title is longer. The label under the app's icon and the assistant's name stay "Otto".

## Short description

At most 80 characters.

> Talk to an AI mechanic that reads your car's codes and live data as you speak

## Full description

At most 4,000 characters. Remove the last line when Otto leaves testing.

> Engine light on? Call Otto and ask. He reads your car while you talk and tells you what's wrong in plain words.
>
> Otto is an AI mechanic. Plug a Bluetooth LE OBD2 adapter into your car, tap Call Otto, and talk the way you would to a friend who knows cars. He reads the trouble codes and the live data during the call, so his answers are about your car.
>
> FIND THE CAUSE
> • Hear what a code means, how serious it is, and what to check first.
> • See the freeze frame: what the engine was doing when the car stored the code.
> • Run simple tests with Otto, one step at a time, while he watches the live readings.
> • For some engines, see a map of the places that tend to leak.
> • Get a rough cost range for many common codes, so you know what a repair could run to.
>
> FIX IT AND CLEAR IT
> • Follow a step-by-step repair guide where Otto has one for your car.
> • Ask Otto to clear the codes after the repair. He tells you what clearing does first.
> • Check whether the car is ready for an emissions test.
>
> KEEP TRACK
> • Keep a garage of your cars, with every scan.
> • Log repairs and service, and see what's due next.
> • Look back at recorded drives, reading by reading.
> • Look up safety recalls and owner complaints for your make, model and year.
> • Read any past call again. The text is saved on your phone.
>
> BUYING A CAR?
> • Plug into a car that isn't yours and check it. Nothing is added to your garage.
>
> WHAT YOU NEED
> • A Bluetooth LE OBD2 adapter based on ELM327.
> • A car with an OBD2 port. Most cars sold in the US since 1996 have one.
> • No adapter yet? You can still call and ask about a noise, a smell or a warning light.
>
> GOOD TO KNOW
> • Otto can be wrong. Ask a mechanic before any repair that affects safety, such as brakes or steering.
> • Keep your eyes on the road. Park before you look at the screen or run a test.
> • During a call, your voice goes to one AI service to become text, and the words go to another for an answer, or to a backup when that one is down. Other companies run these services. Before the first call, Otto names them and asks for your permission. He keeps no recordings.
> • While Help improve Otto is on, a copy of each call's text also goes to Otto's server. You can turn that off in Settings.
>
> Otto is in testing. Tell him what he got wrong, and it helps us fix it.

## Graphics

The images are in `docs/play/graphics/`. The screenshots tell one story: a 1998 Jeep Cherokee with code P0171, from the light to the fix. The car data is simulated.

| Play field | File | Size | Caption | Alt text |
| --- | --- | --- | --- | --- |
| App icon | `graphics/icon-512.png` | 512 x 512 | | |
| Feature graphic | `graphics/feature-1024x500.png` | 1024 x 500 | "The mechanic you can call." | |
| Phone screenshot 1 | `graphics/1-home-trouble.png` | 1080 x 1920 | "Engine light on? Call Otto." | Home screen for a Cherokee: Engine light on, one active code, and the Call Otto button |
| Phone screenshot 2 | `graphics/2-call-words.png` | 1080 x 1920 | "Ask what the light means" | Live words of a call about code P0171 |
| Phone screenshot 3 | `graphics/3-call-verdict.png` | 1080 x 1920 | "He tests it with you" | Finished fuel trim test that points to a vacuum leak |
| Phone screenshot 4 | `graphics/4-call-leak-map.png` | 1080 x 1920 | "Then shows you where to look" | Engine map with six numbered places to check for a leak |
| Phone screenshot 5 | `graphics/5-freeze-frame.png` | 1080 x 1920 | "See what the car saw" | Trouble code page with the readings the car saved when P0171 set |
| Phone screenshot 6 | `graphics/6-live-data.png` | 1080 x 1920 | "Watch the engine live" | Live engine readings with graphs |
| Phone screenshot 7 | `graphics/7-logbook.png` | 1080 x 1920 | "Every repair, written down" | Logbook with repairs, service and codes |
| Phone screenshot 8 | `graphics/8-home-clear.png` | 1080 x 1920 | "Clear the light once it's fixed" | Home screen that says All clear |

Play Console asks which images were made or edited with AI. Kevin chose to label the feature graphic and all eight screenshots, because Claude designed the graphic and the caption pages. The app screens inside them are real renders of the app. The video field is empty until the new promo is ready.

Make the screenshots again after the app's look changes:

1. Run `./gradlew :androidApp:testDebugUnitTest --tests '*StoreShotsTest'`. It writes `store-*.png` to `androidApp/build/screens`.
2. Run `python tools/release/store_screenshots.py play androidApp/build/screens docs/play/graphics`. It adds the captions and a plain status bar.

Show only what the app shows. Kevin ruled this on 2026-12-21. Each image uses a real app screen, and each line of text names a feature that works today.

The feature graphic is a 1024 x 500 browser screenshot of `tools/release/play_banner.html`. It puts the tagline beside a real call screen, `site/screens/call-verdict.webp`, so make the website's screens first. It went to Google on 2026-12-21, after the first version, which had made-up chat bubbles. Play wants it with no transparency, no phone frame, and no copy of the app icon.
