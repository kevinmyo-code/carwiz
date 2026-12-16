import OttoShared
import SwiftUI

@main
struct OttoApp: App {
    @Environment(\.scenePhase) private var scenePhase
    @StateObject private var call: CallModel
    @StateObject private var memory: MemoryModel
    private let phone: OttoPhone

    init() {
        let phone = OttoPhone(backendUrl: OttoApp.backendUrl, tokens: KeychainTokenStore())
        self.phone = phone
        _call = StateObject(wrappedValue: CallModel(phone: phone))
        _memory = StateObject(wrappedValue: MemoryModel(phone: phone))
    }

    var body: some Scene {
        WindowGroup {
            RootView(screenshot: UserDefaults.standard.string(forKey: "OttoScreen"))
                .environmentObject(call)
                .environmentObject(memory)
        }
        .onChange(of: scenePhase, initial: true) { _, phase in
            phone.garage.shown(on: phase == .active)
        }
    }

    private static var backendUrl: String {
        Bundle.main.object(forInfoDictionaryKey: "OttoBackendURL") as? String ?? ""
    }
}

enum AppScreen {
    case home
    case settings
    case memory
}

struct RootView: View {
    let screenshot: String?
    @EnvironmentObject private var call: CallModel
    @EnvironmentObject private var memory: MemoryModel
    @State private var screen = AppScreen.home

    var body: some View {
        if let fixed = screenshot.flatMap({ CallShown.screenshots[$0] }) {
            CallScreen(shown: fixed, time: "1:24", demoVoice: false, onLeave: {}, onHangUp: {}, onSwitch: { _ in }, onMute: { _ in }, onType: { _ in })
        } else if let fixed = screenshot.flatMap({ MemoryShown.screenshots[$0] }) {
            MemoryScreen(shown: fixed, onForget: { _ in }, onForgetEverything: {}, onUndo: { _ in }, onUndoGone: { _ in }, onBack: {})
        } else if screenshot == "settings" {
            SettingsScreen(remembers: true, onRemembers: { _ in }, onOpenMemory: {}, onBack: {})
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
            switch screen {
            case .home:
                HomeScreen(callLive: call.live, onCall: call.call, onSettings: { screen = .settings })
            case .settings:
                SettingsScreen(
                    remembers: memory.remembers,
                    onRemembers: memory.remember,
                    onOpenMemory: {
                        memory.show()
                        screen = .memory
                    },
                    onBack: { screen = .home }
                )
            case .memory:
                MemoryScreen(
                    shown: memory.shown,
                    onForget: memory.forget,
                    onForgetEverything: memory.forgetEverything,
                    onUndo: memory.undo,
                    onUndoGone: memory.undoGone,
                    onBack: {
                        memory.leave()
                        screen = .settings
                    }
                )
            }
        }
    }
}
