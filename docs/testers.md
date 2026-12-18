# Welcome to the Otto test

This page is the note Kevin sends to the friends who test Otto's faster voice. Kevin fills in the two blanks marked `<…>` before he sends it.

---

Thanks for testing Otto. Otto is a mechanic you can talk to. Plug an OBD2 adapter into your car, open the app, and call Otto about anything the car is doing.

You are testing a faster voice. It should answer sooner than a normal phone assistant. Tell me when it doesn't.

## Get started

1. Install Otto from `<install link>`.
2. Open **Settings** and turn on **Test voice: straight from this phone**. Keep the stack on **All Gemini** unless Kevin asks you to try **Gemini with Cartesia** or **Gemma with Cartesia**.
3. Tap **Call Otto** and talk the way you would to a friend who knows cars.

## Limits

- **30 minutes of talk a day.** Only the time that you or Otto speak counts, not the time the line is open. When you run out, Otto says so and tells you when the minutes come back. They reset at 4 PM in California in winter, which is midnight UTC.
- **15 minutes a call.** Otto wraps up and hangs up, and you can call him straight back.
- **Quiet lines end.** After 30 seconds of silence Otto asks "Still there?". After 30 more he says goodbye and hangs up.

## Tell me what went wrong

- On Android, say "Otto, send feedback" during a call and say what happened. It reaches me with the call.
- On iPhone, or if the call failed, text me at `<number>` with the time of the call and what you said.
- The most useful reports say what you asked, what Otto said, and whether the answer came too slowly, was wrong, or cut you off.

## What Otto keeps

- Otto keeps the text of each call, not the audio, so I can read where he went wrong. Turn off **Help improve Otto** in Settings to stop that. Settings can also delete what was sent.
- With **All Gemini**, your voice goes to Google's Gemini to become text, and Otto's replies come back from Gemini as speech. With a Cartesia stack, Cartesia does both. Your words go to a language model to make Otto's answer: Google's Gemini, run by Google Cloud's Vertex AI, or Gemma on Amazon Bedrock for **Gemma with Cartesia**.
- Don't say anything on a call that you wouldn't want me to read.

## Known rough edges

- On a Cartesia stack, a few short lines, such as "Mm-hm" and "Still there?", are in a different voice from Otto's answers.
- A car made before 1996 may not have the OBD2 port that Otto reads.
