import OttoShared
import SwiftUI

@main
struct OttoApp: App {
    @StateObject private var call: CallModel
    @StateObject private var memory: MemoryModel
    @StateObject private var pastCalls: PastCallsModel

    init() {
        let phone = OttoPhone(backendUrl: OttoApp.backendUrl, tokens: KeychainTokenStore())
        _call = StateObject(wrappedValue: CallModel(phone: phone))
        _memory = StateObject(wrappedValue: MemoryModel(phone: phone))
        _pastCalls = StateObject(wrappedValue: PastCallsModel(phone: phone))
    }

    var body: some Scene {
        WindowGroup {
            RootView(screenshot: UserDefaults.standard.string(forKey: "OttoScreen"))
                .environmentObject(call)
                .environmentObject(memory)
                .environmentObject(pastCalls)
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
    case pastCalls
    case transcript(String)
}

struct RootView: View {
    let screenshot: String?
    @EnvironmentObject private var call: CallModel
    @EnvironmentObject private var memory: MemoryModel
    @EnvironmentObject private var pastCalls: PastCallsModel
    @State private var screen = AppScreen.home

    var body: some View {
        ZStack(alignment: .bottom) {
            shownScreen
            if screenshot == nil, let toast = pastCalls.shown.toast {
                Toast(text: toast.text, key: toast.id, shownFor: toast.shownFor, onGone: { pastCalls.toastGone(toast) })
            }
        }
    }

    @ViewBuilder
    private var shownScreen: some View {
        if let fixed = screenshot.flatMap({ CallShown.screenshots[$0] }) {
            CallScreen(shown: fixed, time: "1:24", demoVoice: false, onLeave: {}, onHangUp: {}, onSwitch: { _ in }, onMute: { _ in }, onType: { _ in })
        } else if let fixed = screenshot.flatMap({ MemoryShown.screenshots[$0] }) {
            MemoryScreen(shown: fixed, onForget: { _ in }, onForgetEverything: {}, onUndo: { _ in }, onUndoGone: { _ in }, onBack: {})
        } else if screenshot == "settings" {
            SettingsScreen(remembers: true, onRemembers: { _ in }, onOpenMemory: {}, onBack: {})
        } else if let fixed = screenshot.flatMap({ PastCallsShown.screenshots[$0] }) {
            PastCallsScreen(calls: fixed.calls, onOpen: { _ in }, onDeleteAll: {}, onBack: {})
        } else if screenshot == "transcript" || screenshot == "delete-call" {
            TranscriptScreen(call: PastCallsShown.fixedCall, callLive: false, onCall: {}, onDelete: {}, onBack: {}, startsAsking: screenshot == "delete-call")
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
            appScreen
        }
    }

    @ViewBuilder
    private var appScreen: some View {
        switch screen {
        case .home:
            HomeScreen(
                callLive: call.live,
                lastCall: pastCalls.shown.homeLine,
                onCall: call.call,
                onSettings: { screen = .settings },
                onPastCalls: { screen = .pastCalls }
            )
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
        case .pastCalls:
            pastCallsScreen
        case let .transcript(id):
            if let found = pastCalls.shown.found(id) {
                TranscriptScreen(
                    call: found,
                    callLive: call.live,
                    onCall: {
                        screen = .home
                        call.call()
                    },
                    onDelete: {
                        pastCalls.delete(found)
                        screen = .pastCalls
                    },
                    onBack: { screen = .pastCalls }
                )
            } else {
                pastCallsScreen
            }
        }
    }

    private var pastCallsScreen: some View {
        PastCallsScreen(
            calls: pastCalls.shown.calls,
            onOpen: { screen = .transcript($0.id) },
            onDeleteAll: pastCalls.deleteAll,
            onBack: { screen = .home }
        )
    }
}
