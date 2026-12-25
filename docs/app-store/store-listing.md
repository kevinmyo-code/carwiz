# App Store listing

This page holds the text and the screenshots of Otto's App Store listing, so that a session can fill in App Store Connect from the repository. It follows [the Google Play listing](../play/store-listing.md), with Apple's field limits. Kevin reviews it before the first submission. TestFlight testers see only the "What to Test" text, so this listing matters first for the full App Store release.

## App information

| Field | Limit | Value |
| --- | --- | --- |
| Name | 30 characters, unique on the store | Otto's Car Diagnostics, the same as on Google Play. The label under the icon stays "Otto". |
| Subtitle | 30 characters | The mechanic you can call |
| Bundle id | Fixed after the first upload | `com.kevinmyo.otto` |
| SKU | Kevin's own id, never shown | `otto-ios` |
| Primary category | | Utilities |
| Secondary category | | Lifestyle |
| Price | | Free |
| Availability | | United States and Singapore, as on Google Play |
| Privacy policy URL | | <https://github.com/kevinmyo-code/carwiz/blob/dev/docs/privacy-policy.md> |
| Support URL | Required | <https://github.com/kevinmyo-code/carwiz/issues>, until Otto has a site |
| Copyright | | 2026 Kevin's legal name, as the seller name shows it |

The App Store has no Auto & Vehicles category. Utilities fits a tool that reads the car.

## Promotional text

At most 170 characters. Kevin can change it without a new build.

> Engine light on? Plug in a Bluetooth adapter and call Otto. He reads the car while you talk, tests it with you, and tells you what to check first.

## Description

At most 4,000 characters. This is the Play description with the iPhone's differences. It leaves out the line about testing, because Apple's guideline 2.2 keeps betas off the App Store.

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
> • Read any past call again. The text is saved on your iPhone.
>
> BUYING A CAR?
> • Plug into a car that isn't yours and check it. Nothing is added to your garage.
>
> WHAT YOU NEED
> • A Bluetooth LE OBD2 adapter based on ELM327. Adapters that pair in iPhone Settings with a PIN use classic Bluetooth and do not work with iPhone.
> • A car with an OBD2 port. Most cars sold in the US since 1996 have one.
> • No adapter yet? You can still call and ask about a noise, a smell or a warning light.
>
> GOOD TO KNOW
> • Otto can be wrong. Ask a mechanic before any repair that affects safety, such as brakes or steering.
> • Keep your eyes on the road. Park before you look at the screen or run a test.
> • During a call, your voice goes to one AI service to become text, and the words go to another for an answer, or to a backup when that one is down. Other companies run these services. Before the first call, Otto names them and asks for your permission. He keeps no recordings.
> • While Help improve Otto is on, a copy of each call's text also goes to Otto's server. You can turn that off in Settings.

## Keywords

At most 100 characters, commas with no spaces. The name and the subtitle already count, so these leave out "Otto", "car", "diagnostics", and "mechanic".

> OBD2,OBD,check engine,scanner,trouble code,ELM327,repair,engine light,DTC,auto

## What to Test

TestFlight shows this to testers with each build. Up to 4,000 characters.

> Thanks for testing Otto. Tap Call Otto and talk the way you would to a friend who knows cars. Without an adapter, Otto answers general questions. With a Bluetooth LE OBD2 adapter plugged in, add your car, scan it, and ask about your car's codes. Tell Kevin what Otto got wrong, what was slow, and when he cut you off.

## Screenshots

`python tools/release/store_screenshots.py app-store SCREENSHOTS_DIR docs/app-store/screenshots` makes them from the `ios-simulator` artifact of a `checks` run that built the iPhone app, or of an `ios` run that you start by hand. The simulator shots are 1170 x 2532 and show made-up car data. Make them again before the first submission, because the iPhone screens are still changing.

| App Store Connect slot | Folder | Size |
| --- | --- | --- |
| iPhone 6.9" display | `screenshots/6.9/` | 1320 x 2868 |
| iPhone 6.3" display | `screenshots/6.3/` | 1206 x 2622 |

Apple's specification on 2026-12-19 lists the 6.3" slot, "iPhone with Dynamic Island (medium display)", as required, and scales the 6.9" set for the larger slots. Upload both folders, in file order:

1. "Engine light on? Call Otto."
2. "Ask what the light means"
3. "He watches the engine with you"
4. "See what the car saw"
5. "Watch the engine live"
6. "Know what to do next"
7. "Every repair, written down"
8. "Look back at any drive"

The app icon comes from the build, so App Store Connect asks for no icon file.
