# App Store listing

This page holds the text and the screenshots of Otto's App Store listing, so that a session can fill in App Store Connect from the repository. It follows [the Google Play listing](../play/store-listing.md), with Apple's field limits. Kevin reviews it before the first submission. TestFlight testers see only the "What to Test" text, so this listing matters first for the full App Store release.

## App information

| Field | Limit | Value |
| --- | --- | --- |
| Name | 30 characters, unique on the store | Otto. If Apple says the name is taken, use "Otto: Car Mechanic". |
| Subtitle | 30 characters | A mechanic you can talk to |
| Bundle id | Fixed after the first upload | `com.kevinmyo.otto` |
| SKU | Kevin's own id, never shown | `otto-ios` |
| Primary category | | Utilities |
| Secondary category | | Lifestyle |
| Price | | Free |
| Availability | | United States, as on Google Play |
| Privacy policy URL | | <https://github.com/kevinmyo-code/carwiz/blob/dev/docs/privacy-policy.md> |
| Support URL | Required | <https://github.com/kevinmyo-code/carwiz/issues>, until Otto has a site |
| Copyright | | 2026 Kevin's legal name, as the seller name shows it |

The App Store has no Auto & Vehicles category. Utilities fits a tool that reads the car.

## Promotional text

At most 170 characters. Kevin can change it without a new build.

> Plug a Bluetooth OBD2 adapter into your car and call Otto. He reads the codes and live data while you talk, and answers in plain words.

## Description

At most 4,000 characters. This is the Play description with the iPhone's differences: the iPhone app has no feedback by voice and no deeper look yet.

> Otto turns your iPhone and a Bluetooth LE OBD2 adapter into a mechanic you can talk to.
>
> Plug the adapter into your car's OBD2 port, open Otto, and tap Call Otto. Ask about the check-engine light, a noise, or a warning on the dash, the way you would ask a friend who knows cars. Otto reads your car's trouble codes and live data while you talk, and answers in plain words.
>
> What Otto does
> • Reads trouble codes and explains what they mean, how serious they are, and what to check first.
> • Reads the freeze frame: what the car was doing when it stored a code.
> • Shows readiness monitors, so you know whether the car is ready for an emissions test.
> • Watches live data, such as engine speed, coolant temperature, and fuel trims, during the call.
> • Walks you through simple live tests, one step at a time.
> • Clears codes when you ask, after the repair is done, and tells you what clearing does.
> • Decodes your VIN and keeps a garage of your cars, with each scan.
> • Keeps a logbook of repairs and service, and shows when the next service is due.
> • Keeps the text of each call on your iPhone, so you can read it again later.
>
> What you need
> • A Bluetooth LE OBD2 adapter based on ELM327. Adapters that pair in iPhone Settings with a PIN, such as 1234, use classic Bluetooth and do not work with iPhone.
> • A car with an OBD2 port. Most cars sold in the US since 1996 have one.
>
> Otto is in testing. Answers can be wrong. Do not use Otto while driving in a way that takes your eyes off the road, and ask a mechanic before a repair that affects safety.

## Keywords

At most 100 characters, commas with no spaces. The name and the subtitle already count, so these leave out "Otto" and "mechanic".

> OBD2,OBD,check engine,car diagnostic,scanner,trouble code,ELM327,car repair,engine light,auto,DTC

## What to Test

TestFlight shows this to testers with each build. Up to 4,000 characters.

> Thanks for testing Otto. Tap Call Otto and talk the way you would to a friend who knows cars. Without an adapter, Otto answers general questions. With a Bluetooth LE OBD2 adapter plugged in, open the garage, scan, and ask about your car's codes. Tell Kevin what Otto got wrong, what was slow, and when he cut you off.

## Screenshots

`python tools/release/app_store_screenshots.py SCREENSHOTS_DIR docs/app-store/screenshots` makes them from the `ios-simulator` artifact of the `ios` workflow. Each page has a one-line caption, as on Play, with the same captions. The simulator shots are 1170 x 2532 and show made-up car data.

| App Store Connect slot | Folder | Size |
| --- | --- | --- |
| iPhone 6.9" display | `screenshots/6.9/` | 1320 x 2868 |
| iPhone 6.3" display | `screenshots/6.3/` | 1206 x 2622 |

Apple's specification on 2026-12-19 lists the 6.3" slot, "iPhone with Dynamic Island (medium display)", as required, and scales the 6.9" set for the larger slots. Upload both folders, in file order:

1. "See what your car is saying"
2. "Just call and ask"
3. "See what the car saw"
4. "Watch live data"
5. "Your car at a glance"
6. "Keep your car's logbook"
7. "Every call, saved"
8. "Read any call again"

The app icon comes from the build, so App Store Connect asks for no icon file.
