# The iOS build

Kevin ruled on 2026-12-12 that iOS starts now, in parallel with Android. This page says how the iPhone app is built, what it costs, what Kevin must set up for TestFlight, and what is not built yet.

## What is built

The iPhone app is a thin slice. It shows Home and the call screen in the Switchboard style, in light and dark, and it calls Otto through the same voice code as Android.

Home and the call screen use the Operator brand, as Android does: the dial on the jade call pill and call keys, and the Punched icons. `python tools/brand/make_ios_assets.py` writes the icons into `iosApp/Otto/Assets.xcassets` as template PDFs, from the same SVGs as the Android drawables.

| Part | Where |
| --- | --- |
| SwiftUI screens, the app entry, and the Keychain store for the install token | `iosApp/Otto/` |
| The XcodeGen spec that makes the Xcode project | `iosApp/project.yml` |
| The `OttoShared` framework that Swift imports | `shared/ios` |
| The mic, the speaker, and audio routing on one `AVAudioEngine` | `shared/ios`, `AvAudio*.kt` and `CallAudioGraph.kt` |
| Direct voice over Foundation URL loading: Cartesia over WebSockets, Claude Haiku 5.5 at Anthropic over server-sent events, its stand-in on Bedrock over the AWS event stream, the memory distil over Bedrock's Converse API, and the `shared/backend` clients for install registration and recalls | `shared/ios`, `Foundation*.kt`, under `DirectVoice` in `shared/graph`, which Android builds too |

An iPhone call looks up the car's NHTSA recalls through the backend, as an Android call does.

Swift calls one Kotlin class, `OttoPhone`. It starts and ends a call, switches the audio mode, mutes the mic, takes typed text, and reports the call state, the transcript, the call's cards, the mute, and the voice route on the main thread. It also reads and sets the "Remember between calls" switch, and opens the memory screen as an `OpenMemory`, which reports what Otto keeps and takes the forgets until Swift closes it. It opens the call history as an `OpenPastCalls`, which reports the past calls and the past call toasts and takes the deletes. Swift opens it once, when the app starts, so the "Call saved to Past calls" toast shows after every call.

The call keys match Android's (#220): Mute, Speaker, and Chat, then Photo and App, in one row, with the Hang up pill under them. Mute calls `OttoCall.mute` in `shared/voice`, the same entry point Android uses, so the mic stops and the open turn closes and gets its answer. Speaker toggles between the loudspeaker and the car, or the earpiece when no car or Bluetooth headset is connected. Both apps read the keys, the state word, and the hold from `CallControls` in `shared/voice`, so a rule changes once.

A call plays through the car when the iPhone is connected to it, as on Android (#195). `AvBluetoothWatch` looks for a hands-free, Bluetooth LE, or CarPlay device among the inputs that the audio session offers, when the call routes and at each route change, and passes the answer through `CallAudio.bluetooth`. `AudioModeSwitch` in `shared/voice` then picks the route for both apps.

An audio interruption, such as a phone call or an alarm, puts the call on hold. `AvAudioRouting` reports it as a lasting loss, because iOS does not promise to say when the interruption ends. The screen says "On hold" with "Tap Speaker to resume" under it, as Android does for a lasting loss. The hold ends when iOS reports the end, when the app comes back on screen, or when the user taps Speaker, whichever first gets the audio session back. Any spoken route that works ends the hold, so a switch to Chat and back to Speaker during a hold also resumes. `RouteHolds` in `shared/voice` keeps that rule. When the call ends or switches to Chat, the audio session is released with `notifyOthersOnDeactivation`, so the user's music can start again.

A spoken call sets the audio session's category before `CallAudioGraph` builds the engine, so that echo cancellation starts on the input the call will use. A call that starts as Chat only leaves the session alone.

A route change re-installs the mic tap. If the input reports no sample rate or no channels at that moment, the tap waits for the next route change. The log line starts with `MIC HAS NO INPUT`.

Swift sees each Kotlin enum entry in lower case, split into words only at underscores. So `CallState.PickingUp` is `CallState.pickingup` in Swift, and `AudioMode.ChatOnly` is `AudioMode.chatonly`. Kotlin/Native writes these names into the framework header, and it cannot make that header on Linux. Check each new Swift use of a Kotlin enum against this rule.

The call screen uses the Focus layout from #318, as Android does. In a voice call with the chat closed, no words from the call show, and the card stage shows the code and live gauge cards with their row of squares. Chat only shows the transcript. During a voice call, the Chat key opens the transcript and the message field, and the call goes on with the same audio route. `LiveCallScreen` holds whether the chat is open, so the chat closes when the call screen goes away. The cards come from `OttoCall.deck` in `shared/voice`, through `DeckView` in `shared/ios`.

The iPhone has a garage and reaches the adapter over Bluetooth LE (#335). Home has the same layout as Android: the picked car's name or the row of car names, the adapter key, the Settings gear, then the car's picture and everything about the car in one page that scrolls, with the Call Otto pill at the foot. See [Home](design/switchboard.md). It has [the 3D car](architecture.md#the-3d-car) and the walk that photographs it, which holds the phone upright only. Its Rename opens the same rename sheet. A scan finds BLE adapters, connects to the one picked, and reads the car. The new car sheet offers to add a car that the scan found. `OttoPhone` builds the same `OttoGraph` from `shared/graph` as Android, so the garage, the link, and the car tools are wired once for both apps, and a call reads the car's codes and live data. `PhoneGarage` in `shared/ios` gives Swift the car actions over that graph. See [Bluetooth LE on the iPhone](architecture.md#bluetooth-le-on-the-iphone). iOS asks for Bluetooth at the first scan, with the usage string in `iosApp/project.yml`. The link also runs while the app is off screen. See [the link off screen](architecture.md#the-link-off-screen-on-the-iphone).

Not my car on Home shows the check of a car the user may buy, as on Android. `PhoneCarCheck` in `shared/ios` gives Swift its actions and hands it a `CarCheckView`, which `shared/ios` flattens from the `CarCheck` of `shared/voice`. The view already says which headline shows, whether the VIN can be edited, and which button fixes a failed lookup, so Swift only picks words and draws. `CarCheckModel` turns it into a `CheckShown`, and the screen is in `iosApp/Otto/CarCheck`. The start sits in one scroll view, not in the `ViewThatFits` that the rest of Home uses, because `ViewThatFits` can swap the view when the keyboard opens and drop the VIN field's focus. A result scrolls above the call pill. See [the car check](design/switchboard.md#the-car-check).

The Car screen's Maintenance block lists up to three due rows, most urgent first, and opens Maintenance (#486), as on Android. Maintenance shows the summary, the odometer, every service item's due row, and the Logbook row. Logbook is a table of the entries, the codes each scan found, and the code clears, newest first, with the All, Service, and Codes filters, and an entry opens Logbook entry, which edits or deletes it. An entry can hold a cost, who did the work, and a note. The ranking and the summary come from `shared/garage` through `MaintenanceView` in `shared/ios`, and an edit or delete names the entry by the frozen text of its fields, through `StoredEntryView.name`, so that a change synced from another phone never makes an open page point at another entry. Share car history makes a sealed PDF or a spreadsheet for a buyer and opens the share sheet, as on Android. `PhoneGarage.sharedHistory` gives Swift what `SharedHistory` in `shared/garage` lets the buyer see, and `PhoneReports` gets the seal from Otto's backend. Share scan, opened from Car and Codes, makes a one-scan PDF for a mechanic in the same way, through `PhoneGarage.sharedScan` and `SharedScan`.

The Car screen shows Otto's take above Codes, as on Android. `SavedCar.ottosTake` in `shared/garage` ranks the steps, and `TakeView` in `shared/ios` carries them to Swift, with the open issues from the memory shelf while Remember between calls is on. See [Otto's take](design/switchboard.md#ottos-take-on-the-car-screen).

Otto remembers between calls on the iPhone, as on Android (#327). Home has the Settings gear. Settings has the Past calls row, the Appearance section with Android's three choices, and the "Your data" section with the "Remember between calls" switch, on for a new install, and the "What Otto remembers" row. The memory screen lists what Otto keeps, forgets one item with a single tap and a 6 s "Note forgotten" toast with Undo, and has Forget everything. Each call is kept on the phone after it ends, so that the distil can read it, and the distil goes through the backend as a `distil` turn. The memory and past-call folders are marked to be left out of iCloud and computer backups, which Apple calls guidance, not a guarantee. The garage folder is backed up, as Android backs up the garage. Car memories work too, because memory knows the garage's cars. Settings has Help improve Otto and Delete my uploaded transcripts. Delete my data deletes in the same order as on Android, through `DataDeletion` in `shared/graph`. Each app hands it only its own files, as `OwnFiles`.

Drive alerts show as iPhone notifications. `DriveAlerts` in `shared/graph` picks them for both apps, and `DriveAlertNotifications` in Swift posts them. iOS asks for notifications once the user has allowed Bluetooth. When the user has said no, OBD adapter says that alerts are off and links to the app settings.

OBD adapter has Share debug log, as on Android. `RollingLog` in `shared/garage` holds the size rule for both apps: 3 parts of at most 1 MB. The iPhone keeps the parts in `logs` under Application Support, which iOS is asked to leave out of backups. A shared copy goes to `logs` in the temporary folder, and a logbook PDF goes to `logbooks` there. Delete my data removes both.

While a call is live and the call screen is closed, a jade call bar shows at the top of every screen, and a tap returns to the call. When Otto needs Bluetooth in a call and the user has turned it off for the app, the call screen shows a notice with an App settings button. A scan from a car's screen files on that car. A scan that matched a car opens that car when the user is on a page that shows the scan, which is Home, the car, Add car, or OBD adapter, and leaves any other page open.

Text follows the system text size, up to `xxxLarge`. Home and First run stop at `xxLarge`, because Home does not scroll. `TextSizeLimit.swift` holds both limits. A sheet whose text does not fit fades at its foot while there is more to read, through `FadingScroll`. Its buttons stand side by side when their words fit, and one above the other when they do not.

Past calls works as on Android. Settings has the Past calls row with the last call. Past calls lists each call and has Delete all calls, and a call opens its Transcript, which has the delete icon and the wide call button. Each delete asks first in the same sheet as Android, with the same words, and forgets the call's notes. The deletes and their toasts are `PastCallEdits` in `shared/voice`, shared with Android. With Help improve Otto on, the iPhone uploads a call's transcript, as Android does.

Settings starts with the Account block, as on Android: sign-in with Apple or Google, the line that says how sync goes, Sign out, and Delete my account. `PhoneAccount` in `shared/ios` carries the account and the sync state to Swift. A signed-in phone keeps its cars, logbook, and memory in step with the account through `PhoneSync` in `shared/graph`. Swift adds only the encryption, `CryptoKitCipher`, over CryptoKit. See [account sync](account-sync.md).

A build with no `OTTO_BACKEND_URL` uses the demo voice vendors, as Android does, and the call screen shows a "Demo voice" tag. The app never holds a Gemini key.

## How it builds

There is no Mac. The iPhone app builds on GitHub Actions, in the `ios` workflow in `.github/workflows/ios.yml`, on a hosted macOS runner. The repository is public, so those minutes are free. Codemagic ran this build until 2026-12-16, when the personal account used up its free macOS minutes (494 of 250). `codemagic.yaml` still holds the same build, for the day billing is turned on.

Both run `iosApp/scripts/build_simulator.sh`, which does these steps.

1. Installs XcodeGen, then generates `iosApp/Otto.xcodeproj` from `iosApp/project.yml`. The project and `Info.plist` are generated, never committed.
2. Builds the app for the simulator, unsigned. A build phase in the project runs `./gradlew :shared:ios:embedAndSignAppleFrameworkForXcode`, which builds `OttoShared` for the simulator. The script saves the whole `xcodebuild` output as `xcodebuild.log`. When the build fails, it prints each error and deprecation warning from that log, with the three lines after it.
3. Checks that every recorded clip is in the app bundle.

Then `iosApp/scripts/screenshots.sh` starts a simulator and saves screenshots of Home, the pairing states, seven call screens, Settings, two memory screens, Past calls, Transcript, and the delete sheet, in dark and light. The simulator has no Bluetooth, so these screens are fixed states: `-OttoScreen homecar`, `homeone`, `homemany`, `homephoto`, and `homenopicture` show Home with one car, with three, with a photo, and without one. `addcar`, `pick`, `reading`, `bluetoothoff`, and `notallowed` show Add a car, and `newcar` shows Home with the new car sheet. `-OttoScreen adapter`, `adapternone`, and `adapterlost` show the OBD adapter screen, and `homewaiting` shows Home while the adapter link waits. `homerate` and `homeratewhy` show Home asking how the last call went and what went wrong. `check-start`, `check-vin`, `check-cleared`, and `check-mismatch` show the check of a car the user may buy: before anything is known, with a VIN only, after a read that found codes cleared a short time ago, and with a typed VIN that the car does not match. `homebuild` shows Home offering to tell how the car was built, and `carbuild` shows How it was built above About this car, with a VIN from the car. `vin-none` and `vin-typed` show About this car with no VIN and a typed VIN, and `vin-sheet` shows Car with the sheet that types a VIN open. `vin-camera` shows that sheet with its camera button, which the simulator would hide. `sheet-empty` and `sheet-saved` show Factory options without and with a build sheet, `sheet-add` shows the sheet that takes one, and `sheet-review` shows the options that Otto found. `carfixed` shows Car asking whether a repair worked. `-OttoScreen firstrun` shows First run. `-OttoScreen agree` shows the sheet that asks before the first call. `-OttoScreen maintenance` and `maintenancenone` show Maintenance with and without records, `service-intervals` shows Service intervals, `logbook` and `logbooknone` show Logbook with and without entries, `logbook-add` shows it with the new entry sheet open, `logbook-entry` shows Logbook entry, and `edit-entry` and `delete-entry` show it with the edit sheet or the delete sheet open. `share-history`, `share-history-all`, and `share-history-none` show Share car history as it opens, with every switch on, and with nothing to share, and `share-history-pdf` shows the first page of its PDF. `give-car`, `give-car-waiting`, and `give-car-received` show Give to the new owner before the link is made, while it waits, and once the car is taken. `take-car` and `take-car-ended` show A car for your garage with an offered car and with a link that was already taken. `car3d-none`, `car3d-sending`, and `car3d-stopped` show the 3D car screen before the first model, while photos go up, and after a build that broke. `walk-intro`, `walk-front`, `walk-live`, `walk-report`, `walk-badphotos`, and `walk-build` show the walk around the car: the start, standing in front, walking, the photos that are missing, a full walk whose photos made no car, and the question before the photos are sent. `share-scan` and `share-scan-all` show Share scan with both switches off and both on, and `share-scan-pdf` shows the first page of its PDF. The app shows a fixed call screen with a code card when it is launched with `-OttoScreen call`, and with a live gauge card when it is launched with `-OttoScreen gauge`, and with the misfire card or the leak card when it is launched with `-OttoScreen misfire` or `-OttoScreen leaks`, and in Chat only with a few lines when it is launched with `-OttoScreen chat`, and as a speaker call with the chat open when it is launched with `-OttoScreen voice-chat`, and on hold when it is launched with `-OttoScreen on-hold`. `-OttoScreen call-bluetooth` shows the Bluetooth notice in a call, `call-bar` shows the call bar over Home, `notificationsoff` shows OBD adapter with alerts off, and `delete-data` shows Settings with the Delete my data sheet open. `-OttoScreen settings` shows Settings with the switch on, `-OttoScreen memory` shows a fixed memory screen, and `-OttoScreen forgotten` shows it with the undo toast. `-OttoScreen past-calls` shows three fixed calls, `-OttoScreen transcript` shows a fixed Transcript, and `-OttoScreen delete-call` shows that Transcript with the "Delete this call?" sheet open. `-OttoScreen health-history` shows Health history for a repaired car, and `health-history-on` shows it with codes on. The simulator boots while the app builds. Each screen launches once, is shot in one look, and is shot again after the simulator switches to the other look. A failed screenshot step does not fail the build.

The iPhone app shows Android's words. `python tools/words/swift_words.py` writes `iosApp/Otto/Words.swift` from `androidApp/src/main/res/values/strings.xml`, so you change a word once, in `strings.xml`, and rerun the script. A feature with many words keeps them in its own file, such as `strings_health_history.xml`, which becomes `WordsHealthHistory.swift`. `repo_check` fails when a Swift file differs from its strings file, and when Swift copies a word from `strings.xml` instead of reading it from `Words`.

The `checks` workflow runs the `ios` workflow, as its job `ios / simulator-build`, on every pull request that changes `iosApp/`, `shared/`, `tools/sync/`, the Gradle build, `ios.yml`, or the fonts and sounds that the iPhone app takes from `androidApp/`. Before the build, it compiles `SealedBytes.swift` with `tools/sync/cryptokit/main.swift` and checks the iPhone's sync encryption against `tools/sync/vectors.json`. A push to `dev` runs it when one of these changed since the last commit on `dev` that passed, and a push to `master` always runs it. Outside `master`, [a trial build](one-iphone-build.md#start-with-a-trial-build) of the same files stands in for it once the app is built. The list of paths is `IOS_PATHS` in `tools/checks/ci_paths.py`. A pull request gets screenshots only when it changes `iosApp/`, `shared/ios/`, or the workflow, because the screenshots take most of the run. A push and a run by hand always take them. The log and the screenshots are the `ios-simulator` artifact of the run. To build any branch by hand, run the workflow from the Actions tab, or with `gh api -X POST repos/kevinmyo-code/carwiz/actions/workflows/ios.yml/dispatches -f ref=dev -f inputs[ref]=<branch>`. The Linux job `gradle-build` still compiles the iOS side of every shared module, so most Kotlin mistakes fail there first.

## Codemagic minutes

Codemagic's free plan for a personal account gives 250 build minutes a month on an M2 Mac mini, as the account's billing page showed on 2026-12-16. Estimated cost per build, not measured yet:

| Build | Minutes |
| --- | --- |
| First build, with empty caches | about 15 |
| Later builds, with Gradle and Kotlin/Native cached | about 6 to 8 |

`shared/` changes often, because the voice work lives there. If the minutes run short, narrow `changeset.includes` to `iosApp/`, `shared/ios/`, and `codemagic.yaml`, and start a build by hand after a large shared change.

## Run the first build

Kevin does this once, in the Codemagic web app.

1. Sign in with the GitHub account that owns `kevinmyo-code/carwiz`, and add the repository as an application.
2. When Codemagic asks for the project type, choose the `codemagic.yaml` option. Codemagic reads the workflows from the file on the branch you build.
3. Click **Start new build**. Pick the branch to build, such as `dev`. Pick the workflow **iOS simulator build** (`ios-simulator`).
4. When the build ends, open its **Artifacts** to see the 36 screenshots.

To point a build at the backend, add an environment variable group named `otto_backend` with `OTTO_BACKEND_URL` set to the backend's https origin, and add `groups: [otto_backend]` under `environment` in the `ios-simulator` workflow. Without it, the app uses the demo voice.

## TestFlight and the App Store

The `ios-release` workflow in `.github/workflows/ios-release.yml` runs `iosApp/scripts/archive_release.sh`. It archives the Release build for a real iPhone. The build number is the workflow's run number.

- On a pull request that changes the workflow, the script, `iosApp/project.yml`, or the privacy manifest, and on a manual run with `upload` off, it archives unsigned. That proves the Release build, the privacy manifest, and the bundled clips without an Apple account.
- On a manual run with `upload` on, it signs the archive with automatic signing through an App Store Connect API key and uploads it to App Store Connect. TestFlight shows the build once Apple has processed it, usually within 30 minutes. Upload mode fails early and names each missing secret.

The store listing, the screenshots, the App Privacy answers, the review notes, export compliance, and the age rating are in [docs/app-store](app-store/store-listing.md). The app icon in `iosApp/Otto/Assets.xcassets` is Otto's Ring O mark, `docs/design/brand/mark/ios-1024.svg` rendered at 1024 by 1024 with no alpha.

### What Kevin does once

1. Join the Apple Developer Program at <https://developer.apple.com/programs/enroll/>, as an individual, for $99 a year. The App Store shows Kevin's legal name as the seller. Apple can take up to 2 days to approve.
2. In [Certificates, Identifiers & Profiles](https://developer.apple.com/account/resources/identifiers/list), register the explicit App ID `com.kevinmyo.otto`, named Otto. A bundle id cannot change after the first upload.
3. In the same place, under Devices, register Kevin's iPhone by its UDID. Automatic signing on a fresh runner can refuse to sign when the team has no device.
4. In [App Store Connect](https://appstoreconnect.apple.com/apps), add a new iOS app: name Otto, primary language English (U.S.), bundle id `com.kevinmyo.otto`, SKU `otto-ios`, full access.
5. In App Store Connect, under **Users and Access > Integrations > App Store Connect API**, make a **Team key** with the **Admin** role. Download the `.p8` file. Apple lets you download it once. Only an Admin key can use the cloud-managed distribution certificate that signs the upload.
6. Add four repository secrets in GitHub under **Settings > Secrets and variables > Actions**. `OTTO_BACKEND_URL` is already a repository variable. `GOOGLE_IOS_CLIENT_ID`, a variable, turns on Google sign-in. See [the accounts plan](proposals/accounts.md#what-only-kevin-can-set-up).

   | Secret | Value |
   | --- | --- |
   | `APPLE_TEAM_ID` | The 10-character Team ID from the Membership page of the developer account. The backend's [app check](app-check.md#set-up-the-iphone) reads it too |
   | `ASC_KEY_ID` | The key's Key ID |
   | `ASC_ISSUER_ID` | The Issuer ID above the keys list |
   | `ASC_KEY_P8` | The whole text of the `.p8` file, with its BEGIN and END lines |

   An upload also needs `GOOGLE_SERVICE_INFO_PLIST` for crash reports. See [crash reports](crash-reports.md#set-it-up).

7. Run the `ios-release` workflow on `dev` from the Actions tab with **upload** ticked.
8. In App Store Connect, under TestFlight, add Kevin to an internal group to install the build in the TestFlight app. Internal testers need no review.
9. For friends, make an external group, paste the "What to Test" text from the listing, and add the build. The first build goes through beta review, usually about a day. Then share the group's public link. Up to 10,000 testers, with no minimum.
10. For the full App Store, fill in the listing, the screenshots, App Privacy, the age rating, and the review notes from [docs/app-store](app-store/store-listing.md), pick the build, and submit for review.

[The review notes](app-store/review-notes.md#likely-review-issues) list what Apple's review is likely to ask about.

## Recorded clips and the introduction

The app bundles Android's `androidApp/src/main/assets/fixed_clips` folder as a folder resource: the clips in Sonic's Wade voice as AAC in M4A files, `manifest.json`, and `lines.json`, one copy for both apps. `BundleClipFiles` reads the files from the app bundle, and `AvAudioClipDecoder` decodes each clip to PCM with `AVAudioFile`. `OttoPhone` decodes them once, in the background when it starts, through `ClipsAhead` in `shared/voice`. A call that starts before the decode ends waits for it off the main thread. Each call hands the decoded clips to `ClipPicker` and `AvAudioSpeaker`. The iPhone plays the same recorded pickups, fillers, apologies, daily-limit line and introduction as Android, in Sonic's voice. The ring is still the tone made in code, as on Android. `PhoneGarage` keeps the introduction mark in the iPhone's garage file through `GarageIntroBook`, as Android does, so Kevin's rule on #355 holds here too: a garage file from before the mark that holds a car counts as introduced.

The simulator build fails unless the built `Otto.app` holds `fixed_clips/manifest.json`, `fixed_clips/lines.json`, and every clip file the manifest lists with a matching sha256. The manifest must list clips. `iosApp/scripts/check_bundled_clips.py` does the check, and checks each voice's subfolder the same way. No Mac here can play audio, so the first TestFlight build is checked on Kevin's iPhone:

- On a new install, the first call plays the introduction in Otto's recorded voice, then asks what car you drive.
- The next call plays a recorded pickup, not a chime or a spoken line.
- A slow answer plays a recorded filler, such as "One sec."

## Not built yet

- Classic Bluetooth adapters. The iPhone reaches BLE adapters only.
- A chat-only call off screen. It has no audio running, so iOS can suspend it.
- Proof that Bluetooth works. Nobody has connected an adapter to an iPhone yet, on screen or off.
- Proof that the turn models run on a phone. The iPhone scores speech with Silero VAD and the end of a turn with Smart Turn and turn-1-mini, as Android does. `OrtModels.swift` runs them on ONNX Runtime from its Swift package, and the Kotlin in `app.otto.voice.turn` does the rest. Nobody has run them on an iPhone yet.
- Proof that a hold works. The hold, the resume tap, the route-change guard, and the music coming back were built in a cloud session with no iPhone, so nobody has tried them on a phone.
- Proof that a call works. Nobody has run a call on an iPhone or a simulator yet.
- Proof that [the app check](app-check.md) works. Apple certifies a key only for an app with an App ID, and a simulator has no App Attest, so the first TestFlight build is the first try.

### What the first TestFlight build must show

No test here can run these, so Kevin checks them on an iPhone with an adapter.

- Connect, lock the phone, and drive for 20 minutes. The drive is in Drive history with no gap.
- Clear a code, or let one set, with the phone locked. The alert shows on the lock screen.
- Park, walk out of range for an hour, and come back. Otto reconnects before the app is opened. `Otto/Ble` in the shared debug log says when.
- Turn Bluetooth off for Otto in the iPhone's settings, start a call, and ask for a scan. The notice shows. Turn Bluetooth back on and return. The notice goes away.
- Turn the iPhone's Bluetooth off for a minute with Otto open, then turn it on. Otto reconnects to the same adapter without a new search.
- Leave the call screen during a call. The call bar shows, also with the keyboard up, and returns to the call.
- Open Otto fresh and start a spoken call. The voice log shows `mic on rate=` with a rate above zero, and neither `MIC HAS NO INPUT` nor `echo cancellation off`. Otto does not answer his own voice on the loudspeaker.
- Connect the iPhone to the car's Bluetooth, then start a call. Otto plays in the car, the car's mic hears the driver, and the Speaker key is off. Tap Speaker twice. Otto moves to the phone's loudspeaker and back to the car.
- Connect the car during a call, then turn the car off. The call moves to the car and the Speaker key turns off, then the call moves to the loudspeaker and the key turns on. The voice log shows `bluetooth connected=true`, then `false`.
- Set the text size to its largest step without the accessibility sizes. No button loses its word.
- Share the debug log after the app was suspended. The lines from before are in it.
