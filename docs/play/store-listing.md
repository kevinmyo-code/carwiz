# Google Play store listing

This page holds the text and the graphics of Otto's Google Play store listing, so that a session can fill in Play Console from the repository. The listing is a draft. Kevin reviews it before the closed test goes to review. Testers in a closed test see the listing, and the public sees it only after production access.

## App details

| Field | Value |
| --- | --- |
| App name | Otto |
| Category | Auto & Vehicles |
| Tags | Car maintenance, Vehicle diagnostics |
| Contact email | Kevin's developer account email, set in Play Console |

## Short description

At most 80 characters.

> Plug in an OBD2 adapter and talk to a mechanic about your car.

## Full description

At most 4,000 characters.

> Otto turns your phone and a Bluetooth LE OBD2 adapter into a mechanic you can talk to.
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
> • Looks up safety recalls and owner complaints for your make, model, and year.
> • Decodes your VIN and keeps a garage of your cars, with each scan.
> • Keeps a logbook of repairs and service, and shows when the next service is due.
> • Checks a car you might buy, without adding it to your garage.
> • Keeps the text of each call on your phone, so you can read it again later.
>
> What you need
> • A Bluetooth LE OBD2 adapter based on ELM327.
> • A car with an OBD2 port. Most cars sold in the US since 1996 have one.
>
> Otto is in testing. Answers can be wrong. Do not use Otto while driving in a way that takes your eyes off the road, and ask a mechanic before a repair that affects safety.

## Graphics

The images are in `docs/play/graphics/`. The phone screenshots come from the built Android app's screenshot tests, placed on a 1080 x 1920 page with a one-line caption, because Play rejects images more than twice as tall as they are wide.

| Play field | File | Size |
| --- | --- | --- |
| App icon | `graphics/icon-512.png` | 512 x 512 |
| Feature graphic | `graphics/feature-1024x500.png` | 1024 x 500 |
| Phone screenshot 1 | `graphics/phone-home-trouble-light.png` | 1080 x 1920, "See what your car is saying" |
| Phone screenshot 2 | `graphics/phone-call-voice-light.png` | 1080 x 1920, "Just call and ask" |
| Phone screenshot 3 | `graphics/phone-freeze-frame-light.png` | 1080 x 1920, "See what the car saw" |
| Phone screenshot 4 | `graphics/phone-live-data-light.png` | 1080 x 1920, "Watch live data" |
| Phone screenshot 5 | `graphics/phone-car-light.png` | 1080 x 1920, "Your car at a glance" |
| Phone screenshot 6 | `graphics/phone-logbook-light.png` | 1080 x 1920, "Keep your car's logbook" |
| Phone screenshot 7 | `graphics/phone-past-calls-light.png` | 1080 x 1920, "Every call, saved" |
| Phone screenshot 8 | `graphics/phone-transcript-light.png` | 1080 x 1920, "Read any call again" |

The screenshots show made-up car data.
