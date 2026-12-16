import OttoShared
import SwiftUI

@main
struct OttoApp: App {
    @StateObject private var call = CallModel(phone: OttoPhone(backendUrl: OttoApp.backendUrl, tokens: KeychainTokenStore()))

    var body: some Scene {
        WindowGroup {
            RootView(screenshot: UserDefaults.standard.string(forKey: "OttoScreen"))
                .environmentObject(call)
        }
    }

    private static var backendUrl: String {
        Bundle.main.object(forInfoDictionaryKey: "OttoBackendURL") as? String ?? ""
    }
}

struct RootView: View {
    let screenshot: String?
    @EnvironmentObject private var call: CallModel

    var body: some View {
        if let fixed = screenshot.flatMap({ CallShown.screenshots[$0] }) {
            CallScreen(shown: fixed, time: "1:24", demoVoice: false, onLeave: {}, onHangUp: {}, onSwitch: { _ in }, onMute: { _ in }, onType: { _ in })
        } else if call.onCallScreen {
            CallScreen(
                shown: call.shown ?? CallShown.ringing,
                time: nil,
                startedAt: call.startedAt,
                demoVoice: call.demoVoice,
                onLeave: call.leave,
                onHangUp: call.hangUp,
                onSwitch: call.switchTo,
                onMute: call.mute,
                onType: call.type
            )
        } else {
            HomeScreen(callLive: call.live, onCall: call.call)
        }
    }
}
