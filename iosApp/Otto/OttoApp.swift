import OttoShared
import SwiftUI

@main
struct OttoApp: App {
    @Environment(\.scenePhase) private var scenePhase
    @StateObject private var call: CallModel
    @StateObject private var memory: MemoryModel
    @StateObject private var garage: GarageModel
    @StateObject private var live: LiveModel
    @StateObject private var pastCalls: PastCallsModel
    @StateObject private var driveHistory: DriveHistoryModel
    @StateObject private var homeWarmUp: HomeWarmUpModel
    @StateObject private var helpImprove: HelpImproveModel
    private let phone: OttoPhone

    init() {
        let phone = OttoPhone(backendUrl: OttoApp.backendUrl, tokens: KeychainTokenStore(), onnx: OrtModels())
        self.phone = phone
        _call = StateObject(wrappedValue: CallModel(phone: phone))
        _memory = StateObject(wrappedValue: MemoryModel(phone: phone))
        _garage = StateObject(wrappedValue: GarageModel(phone: phone))
        _live = StateObject(wrappedValue: LiveModel(phone: phone))
        _pastCalls = StateObject(wrappedValue: PastCallsModel(phone: phone))
        _driveHistory = StateObject(wrappedValue: DriveHistoryModel(phone: phone))
        _homeWarmUp = StateObject(wrappedValue: HomeWarmUpModel(phone: phone))
        _helpImprove = StateObject(wrappedValue: HelpImproveModel(phone: phone))
    }

    var body: some Scene {
        WindowGroup {
            RootView(screenshot: UserDefaults.standard.string(forKey: "OttoScreen"))
                .environmentObject(call)
                .environmentObject(memory)
                .environmentObject(garage)
                .environmentObject(live)
                .environmentObject(pastCalls)
                .environmentObject(driveHistory)
                .environmentObject(homeWarmUp)
                .environmentObject(helpImprove)
        }
        .onChange(of: scenePhase, initial: true) { _, phase in
            phone.garage.shown(on: phase != .background)
        }
    }

    private static var backendUrl: String {
        Bundle.main.object(forInfoDictionaryKey: "OttoBackendURL") as? String ?? ""
    }
}

enum AppScreen {
    case home
    case garage
    case car(String)
    case maintenance(String, MaintenancePage)
    case liveData(car: String)
    case driveHistory(String)
    case repairGuides(String)
    case repairGuide(car: String, guide: String)
    case freezeFrame(car: String, code: String)
    case addCar
    case adapter
    case settings
    case memory
    case notices
    case pastCalls
    case transcript(String)
}

struct RootView: View {
    let screenshot: String?
    @EnvironmentObject private var call: CallModel
    @EnvironmentObject private var memory: MemoryModel
    @EnvironmentObject private var garage: GarageModel
    @EnvironmentObject private var live: LiveModel
    @EnvironmentObject private var pastCalls: PastCallsModel
    @EnvironmentObject private var driveHistory: DriveHistoryModel
    @EnvironmentObject private var homeWarmUp: HomeWarmUpModel
    @EnvironmentObject private var helpImprove: HelpImproveModel
    @State private var screen = AppScreen.home
    @State private var callChatOpen = false
    @AppStorage(Appearance.storageKey) private var appearanceKey = Appearance.light.rawValue
    @Environment(\.colorScheme) private var scheme
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        ZStack(alignment: .bottom) {
            shownScreen
            if screenshot == nil, let toast = pastCalls.shown.toast {
                Toast(text: toast.text, key: toast.id, shownFor: toast.shownFor, onGone: { pastCalls.toastGone(toast) })
            }
        }
        .preferredColorScheme(screenshot == nil ? appearance.scheme : nil)
        .onChange(of: call.onCallScreen) { _, _ in
            callChatOpen = false
        }
    }

    private var appearance: Appearance {
        Appearance(rawValue: appearanceKey) ?? .light
    }

    private func choose(_ chosen: Appearance) {
        appearanceKey = chosen.rawValue
    }

    @ViewBuilder
    private var shownScreen: some View {
        if let fixed = screenshot.flatMap({ GarageShot.all[$0] }) {
            GarageShotView(shot: fixed)
        } else if let fixed = screenshot.flatMap({ CallShown.screenshots[$0] }) {
            CallScreen(shown: fixed, car: "Daily driver", time: "1:24", demoVoice: false, onLeave: {}, onHangUp: {}, onSwitch: { _ in }, onChat: { _ in }, onMute: { _ in }, onType: { _ in }, onPhoto: { _ in })
        } else if let fixed = screenshot.flatMap({ LiveShots.all[$0] }) {
            LiveDataScreen(shown: fixed, paused: false, onFocus: { _ in }, onPause: {}, onBack: {})
        } else if let fixed = screenshot.flatMap({ MemoryShown.screenshots[$0] }) {
            MemoryScreen(shown: fixed, onForget: { _ in }, onForgetEverything: {}, onUndo: { _ in }, onUndoGone: { _ in }, onBack: {})
        } else if screenshot == "settings" {
            SettingsScreen(
                appearance: .light,
                onChoose: { _ in },
                lastCall: "Yesterday · Daily driver · 4 min",
                onPastCalls: {},
                helpImprove: true,
                onHelpImprove: { _ in },
                remembers: true,
                onRemembers: { _ in },
                onOpenMemory: {},
                deleteUploads: .closed,
                onAskDeleteUploads: {},
                onDeleteUploads: {},
                onCloseDeleteUploads: {},
                onNotices: {},
                onBack: {}
            )
        } else if let fixed = screenshot.flatMap({ PastCallsShown.screenshots[$0] }) {
            PastCallsScreen(calls: fixed.calls, onOpen: { _ in }, onDeleteAll: {}, onBack: {})
        } else if let fixed = screenshot.flatMap({ DriveHistoryShown.screenshots[$0] }) {
            DriveHistoryScreen(shown: fixed, calendar: { _ in DriveHistoryShown.fixedCalendar }, onPickDay: { _ in }, onPickReading: { _ in }, onBack: {}, startsPicking: screenshot == "drive-history-calendar")
        } else if screenshot == "transcript" || screenshot == "delete-call" {
            TranscriptScreen(call: PastCallsShown.fixedCall, callLive: false, onCall: {}, onDelete: {}, onBack: {}, startsAsking: screenshot == "delete-call")
        } else if call.onCallScreen {
            CallScreen(
                shown: (call.shown ?? CallShown.ringing).chatting(callChatOpen),
                car: callCar,
                time: nil,
                startedAt: call.startedAt,
                demoVoice: call.demoVoice,
                onLeave: call.leave,
                onHangUp: call.hangUp,
                onSwitch: call.switchTo,
                onChat: { callChatOpen = $0 },
                onMute: call.mute,
                onType: call.type,
                onPhoto: call.photoChosen,
                photoTrouble: call.photoTrouble
            )
        } else {
            ZStack(alignment: .bottom) {
                appScreen
                GarageOverlays(garage: garage, callLive: call.live, onJustCheck: call.justCheck)
                if call.heldStart != nil {
                    AiConsentSheet(onAgree: call.agreeToAi, onNotNow: call.notNow)
                }
            }
            .onChange(of: garage.shown.found) { _, found in
                guard found else { return }
                if case .car = screen {} else {
                    screen = .home
                }
                garage.dismissScan()
            }
        }
    }

    @ViewBuilder
    private var appScreen: some View {
        switch screen {
        case .home:
            if firstRun {
                FirstRunScreen(
                    callLive: call.live,
                    onCall: call.call,
                    onChat: call.chat,
                    onGarage: { screen = .garage },
                    onSettings: { screen = .settings }
                )
                .onAppear(perform: homeWarmUp.homeShown)
            } else {
                HomeScreen(
                    garage: garage.shown,
                    callLive: call.live,
                    dark: scheme == .dark,
                    onToggleDark: { choose(scheme == .dark ? .light : .dark) },
                    onCall: call.call,
                    onPick: { car in
                        guard !call.live else { return }
                        garage.select(car)
                    },
                    onAnotherCar: {
                        guard !call.live else { return }
                        garage.selectAnotherCar()
                    },
                    onGarage: { screen = .garage },
                    onOpenCar: { screen = .car($0.id) },
                    onAdapter: { screen = .adapter },
                    onSettings: { screen = .settings }
                )
                .onAppear(perform: homeWarmUp.homeShown)
            }
        case .garage:
            garageScreen
        case let .car(id):
            if let car = garage.shown.cars.first(where: { $0.id == id }) {
                CarScreen(
                    car: car,
                    scan: garage.shown.scan,
                    scanActions: scanActions,
                    callLive: call.live,
                    onRename: { garage.rename(car, to: $0) },
                    onMaintenance: { screen = .maintenance(car.id, .maintenance) },
                    onPhoto: { garage.savePhoto($0, for: car) },
                    onRemovePhoto: { garage.removePhoto(car) },
                    onCall: {
                        if !call.live {
                            garage.select(car)
                        }
                        call.call()
                    },
                    onAsk: { ask in
                        if !call.live {
                            garage.select(car)
                        }
                        call.callAbout(ask)
                    },
                    onLiveData: { screen = .liveData(car: car.id) },
                    onSwitch: { screen = .garage },
                    onDriveHistory: { screen = .driveHistory(car.id) },
                    onGuides: { screen = .repairGuides(car.id) },
                    onOpenCode: { screen = .freezeFrame(car: car.id, code: $0.code) },
                    onBack: { screen = .home }
                )
            } else {
                garageScreen
            }
        case let .repairGuides(id):
            if let car = garage.shown.cars.first(where: { $0.id == id }) {
                RepairGuidesScreen(car: car, onOpen: { screen = .repairGuide(car: id, guide: $0.id) }, onBack: { screen = .car(id) })
            } else {
                garageScreen
            }
        case let .repairGuide(id, guideId):
            if let car = garage.shown.cars.first(where: { $0.id == id }), let guide = car.guides.first(where: { $0.id == guideId }) {
                RepairGuideScreen(car: car, guide: guide, onBack: { screen = .repairGuides(id) })
            } else {
                garageScreen
            }
        case let .maintenance(id, page):
            if let car = garage.shown.cars.first(where: { $0.id == id }) {
                MaintenancePages(car: car, page: page, garage: garage, onPage: { screen = .maintenance(id, $0) }, onCar: { screen = .car(id) })
            } else {
                garageScreen
            }
        case let .liveData(car):
            LiveDataScreen(
                shown: live.shown,
                paused: live.paused,
                onFocus: live.choose,
                onPause: live.togglePause,
                onBack: { screen = .car(car) }
            )
            .onAppear(perform: live.show)
            .onDisappear(perform: live.leave)
            .onChange(of: scenePhase) { _, phase in
                if phase == .background {
                    live.leave()
                } else {
                    live.show()
                }
            }
        case let .driveHistory(id):
            if let car = garage.shown.cars.first(where: { $0.id == id }) {
                DriveHistoryScreen(
                    shown: driveHistory.shown,
                    calendar: driveHistory.calendar,
                    onPickDay: driveHistory.pick,
                    onPickReading: driveHistory.pick,
                    onBack: { screen = .car(id) }
                )
                .onAppear { driveHistory.show(car) }
                .onDisappear(perform: driveHistory.leave)
            } else {
                garageScreen
            }
        case let .freezeFrame(id, code):
            if let car = garage.shown.cars.first(where: { $0.id == id }), let row = car.codes?.rows.first(where: { $0.code == code }) {
                FreezeFrameScreen(code: row, trend: driveHistory.trend, onBack: { screen = .car(id) })
                    .onAppear { driveHistory.showTrend(car, code: code) }
                    .onDisappear(perform: driveHistory.leaveTrend)
            } else {
                garageScreen
            }
        case .addCar:
            AddCarScreen(
                distanceSymbol: garage.distanceSymbol,
                wrongFields: garage.wrongFields,
                onAdd: { screen = .car(garage.addByHand($0)) },
                onBack: { screen = .garage }
            )
        case .adapter:
            AdapterScreen(
                shown: garage.shown,
                actions: ScanActions(onStart: garage.scan, onPick: garage.use, onOpenAppSettings: garage.openAppSettings, onDismiss: garage.dismissScan),
                onForget: garage.disconnect,
                onBack: { screen = .home }
            )
        case .settings:
            SettingsScreen(
                appearance: appearance,
                onChoose: choose,
                lastCall: pastCalls.shown.lastLine,
                onPastCalls: { screen = .pastCalls },
                helpImprove: helpImprove.on,
                onHelpImprove: helpImprove.choose,
                remembers: memory.remembers,
                onRemembers: memory.remember,
                onOpenMemory: { screen = .memory },
                deleteUploads: helpImprove.deleteUploads,
                onAskDeleteUploads: helpImprove.ask,
                onDeleteUploads: helpImprove.delete,
                onCloseDeleteUploads: helpImprove.close,
                onNotices: { screen = .notices },
                onBack: { screen = .home }
            )
        case .notices:
            NoticesScreen(onBack: { screen = .settings })
        case .memory:
            MemoryScreen(
                shown: memory.shown,
                onForget: memory.forget,
                onForgetEverything: memory.forgetEverything,
                onUndo: memory.undo,
                onUndoGone: memory.undoGone,
                onBack: { screen = .settings }
            )
            .onAppear(perform: memory.show)
            .onDisappear(perform: memory.leave)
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

    private var firstRun: Bool {
        guard garage.shown.loaded, garage.shown.cars.isEmpty else { return false }
        if case .another = garage.shown.home {
            return false
        }
        return true
    }

    private var garageScreen: some View {
        GarageScreen(
            shown: garage.shown,
            scanActions: scanActions,
            onOpen: { car in
                if !garage.shown.callLive {
                    garage.select(car)
                }
                screen = .car(car.id)
            },
            onAnotherCar: {
                garage.selectAnotherCar()
                screen = .home
            },
            onDelete: garage.delete,
            onAdd: { screen = .addCar },
            onDisconnect: garage.disconnect,
            onOpenAdapter: { screen = .adapter },
            onBack: { screen = .home }
        )
    }

    private var callCar: String? {
        switch garage.shown.home {
        case let .own(car):
            return car.name
        case .another:
            return GarageWords.anotherCar
        case .none:
            return nil
        }
    }

    private var scanActions: ScanActions {
        ScanActions(onStart: garage.scan, onPick: garage.pick, onOpenAppSettings: garage.openAppSettings, onDismiss: garage.dismissScan)
    }

    private var pastCallsScreen: some View {
        PastCallsScreen(
            calls: pastCalls.shown.calls,
            onOpen: { screen = .transcript($0.id) },
            onDeleteAll: pastCalls.deleteAll,
            onBack: { screen = .settings }
        )
    }
}
