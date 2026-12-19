# Time a turn from adb without speaking

A debug build takes a typed question from adb as if the user had just said it. Use it to measure Otto's turn latency on a phone without speaking each question (#198).

## Send a turn

1. Install a debug build and start a call.
2. Send the question:

   ```sh
   adb shell "am broadcast -a com.kevinmyo.otto.debug.DEBUG_SAY -p com.kevinmyo.otto.debug --es text \"what's wrong with my car\""
   ```

   - The action is the application id followed by `.DEBUG_SAY`. A debug build's application id is `com.kevinmyo.otto.debug`, so the action is `com.kevinmyo.otto.debug.DEBUG_SAY`.
   - Keep `-p com.kevinmyo.otto.debug`. Android 8 and later do not deliver a broadcast with no package to a receiver declared in the manifest.
   - Keep the outer double quotes. `adb shell` joins its arguments into one line for the phone's shell, so an apostrophe in the question breaks the command without them.

3. Read the voice log: `adb logcat -s Otto/Voice`.

## What the voice log shows

The text takes the same path as a final speech-to-text transcript, so the turn logs the usual marks:

- `turn_start state=... via=injected` marks the turn as injected.
- `end_of_turn reason=injected after_last_word_ms=0` marks the moment the broadcast arrived.
- `model_request start ms=`, `model_first_token`, `tool`, and `first_audio after_last_word_ms=` follow as in a spoken turn.

`first_audio after_last_word_ms` is the time from the broadcast to Otto's first audio. It leaves out the turn-end wait and speech to text, which a spoken turn includes.

The log never holds the text. A broadcast with no call running logs `debug_say ignored reason=no_call`. A broadcast with a missing or blank `text` logs `debug_say ignored reason=no_text`. Neither starts a turn.

## Why only the shell can send it

The receiver lives in the `androidApp/src/debug` source set, so a release build has no receiver and no action. It is exported, so adb can reach it, and it requires `android.permission.DUMP`. Only the shell and the system hold that permission, so no other app on the phone can make Otto talk.
