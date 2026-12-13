# Recommendation: iOS strategy

Status: decided on 2026-12-11. Kevin accepted this recommendation. The decision is recorded in [the open decisions](../open-decisions.md). On 2026-12-12 Kevin moved iOS up, so the iPhone app is built now, in parallel with Android. See [the iOS build](../ios.md).

## Recommendation

Choose option (a). Put the OBD protocol, trouble-code decoding, the domain model, the voice turn logic, and the API clients in Kotlin Multiplatform (KMP) modules. Build the Android screens in Jetpack Compose and the iOS screens in SwiftUI. Keep Bluetooth, audio, and permissions in platform code behind small common interfaces.

Declare the iOS targets in the shared modules from the first commit, and build the iPhone app in parallel with the Android app. The Linux CI then compiles the iOS side of the shared code, so code that only runs on the JVM fails the build early.

## Why

- KMP is stable on Android and iOS. Google supports KMP for sharing business logic, and Room, DataStore, ViewModel, and Lifecycle publish iOS artifacts.
- Most LEGION OBD code is already plain Kotlin. `IsoTp.kt`, `Uds.kt`, `ElmReply.kt`, `ElmSetup.kt`, `DtcText.kt`, and `ModuleScanner.kt` import nothing from Android or `java.*`. `ObdResponseParser.kt` has one `String.format` call, at line 250. `Elm327Io.kt` uses `java.io` streams. `DtcDescriptions.kt` uses `android.content.Context` and `org.json`, so it needs a rewrite.
- Voice and Bluetooth are platform code in every option. Sharing the UI does not remove that work.
- A cloud session runs on Linux. It can compile the iOS klibs of a module with no cinterop and no CocoaPods. Linking the app and running iOS tests need a Mac. Option (a) keeps most logic and its tests on Linux.
- The screens are thin, because the product is a voice call. Writing them twice costs less than the logic that (a) shares.
- iOS-only features such as CarPlay, Siri intents, and Live Activities are Swift work in any option. Not checked: how each one fits a Compose Multiplatform app.

## Options compared

| | (a) KMP core, native screens | (b) KMP core, Compose Multiplatform screens | (c) Two native apps |
| --- | --- | --- | --- |
| Shared code | Logic, model, API clients | The same, plus screens | None |
| LEGION reuse on iOS | Yes, after small changes | Yes, after small changes | No. A Swift port is needed. |
| Stability | KMP core is stable | Compose Multiplatform for iOS is stable | Stable |
| iOS screens | SwiftUI, built on a Mac | Shared Compose, with an iOS shell on a Mac | SwiftUI, built on a Mac |
| Work that needs a Mac | iOS screens and platform code | Platform code and the shell | All iOS work |
| Constraint on the Android app now | None | Screens use Compose Multiplatform resources and no Android-only UI libraries | None |
| iOS look and feel | Native | Close to native. Not checked on a device. | Native |
| Bug fixes in protocol code | One fix | One fix | Two fixes |

Option (b) is the fallback. If Mac time is the limit when iOS work starts, move the Compose screens into common code. The core layout below does not change.

## Module layout

Every `shared/*` module is a KMP library with an Android target, `iosArm64`, and `iosSimulatorArm64`. Its `commonTest` tests run on Linux.

| Module | Holds | LEGION source |
| --- | --- | --- |
| `build-logic/` | Convention plugins for KMP and Android modules | None |
| `shared/model` | `Vehicle`, `Vin`, `Dtc`, PID readings, scan reports | `data/local/Vehicle*.kt`, `vehicle/diag/ScanReport.kt` |
| `shared/obd` | ELM327 commands and parsing, ISO-TP, UDS, scan, read, clear, and the generic code list | `vehicle/diag/*`, `vehicle/ObdResponseParser.kt`, `vehicle/Elm327Io.kt` |
| `shared/voice` | The turn state machine, tool declarations, and speech vendor clients | `service/cascade/*`, after the voice stack decision |
| `shared/api` | Clients for the carwiz backend | `backend/*`, after the backend decision |
| `androidApp` | Compose screens, Android transports, audio, permissions, dependency wiring | `ui/*`, `vehicle/ObdTransport.kt`, `vehicle/ObdBluetoothManager.kt` |
| `iosApp/` | An Xcode project, added when iOS work starts | None |

`shared/obd` talks to the adapter through a common byte-stream interface. Each app supplies the transport. A Bluetooth Low Energy transport can use Kable, which supports Android and iOS. Classic Bluetooth has no KMP library, and its use on iOS depends on the open transport decision. `shared/voice` takes common `AudioIn` and `AudioOut` interfaces, and each app implements them with its platform audio API.

## Risks

- Swift export is Beta and needs iOS 18 or later. Until it is stable, iOS calls the shared code through the Objective-C header. Not checked: how well suspend functions and `Flow` read from Swift through that header.
- KMP audio libraries exist on klibs.io, such as KRecorder and kmp-audio-recorder-player. Not checked: their maintenance and latency. Plan on platform audio code.
- Not checked: whether the dependencies of `shared/*` compile for iOS on a Linux host. The first scaffold pull request proves it with `./gradlew compileKotlinIosArm64`.
- iOS builds need macOS and an Apple developer account. Codemagic runs the builds on its cloud Macs, so no Mac is needed. The Apple developer account does not exist yet.
- Classic Bluetooth on iOS: Apple's accessory page says the External Accessory framework talks to MFi accessories over Bluetooth Classic. Not checked: whether a non-MFi ELM327 adapter has any classic path. This risk belongs to the transport decision, not to this one.

## Sources

All read on 2026-12-11.

- Kotlin Multiplatform stability levels: https://kotlinlang.org/docs/multiplatform/supported-platforms.html
- Android developers, Kotlin Multiplatform and the Jetpack KMP library table: https://developer.android.com/kotlin/multiplatform
- Swift export, Beta status and limits: https://kotlinlang.org/docs/native-swift-export.html
- Building Apple targets on a non-Mac host: https://kotlinlang.org/docs/multiplatform/multiplatform-publish-lib-setup.html
- Kable, a KMP Bluetooth Low Energy library: https://github.com/JuulLabs/kable
- Apple accessory programs and the External Accessory framework: https://developer.apple.com/accessories/
- KMP audio libraries, search results only: https://klibs.io/project/criticalAY/KRecorder and https://klibs.io/project/hyochan/kmp-audio-recorder-player
- LEGION imports, read from raw files at commit `d5d0cd8`: https://github.com/kevinmyo-code/legion/tree/d5d0cd88624362a5f477b20ce9f568bd6b8531d3/app/src/main/java/com/kevin/legion/vehicle
