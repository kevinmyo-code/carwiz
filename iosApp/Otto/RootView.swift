import OttoShared
import SwiftUI

struct RootView: View {
    let screenshot: String?
    @EnvironmentObject private var call: CallModel
    @EnvironmentObject private var memory: MemoryModel
    @EnvironmentObject private var garage: GarageModel
    @EnvironmentObject private var carCheck: CarCheckModel
    @EnvironmentObject private var live: LiveModel
    @EnvironmentObject private var codes: CodesModel
    @EnvironmentObject private var pastCalls: PastCallsModel
    @EnvironmentObject private var driveHistory: DriveHistoryModel
    @EnvironmentObject private var homeWarmUp: HomeWarmUpModel
    @EnvironmentObject private var helpImprove: HelpImproveModel
    @EnvironmentObject private var notifications: NotificationAccess
    @EnvironmentObject private var debugLog: DebugLogModel
    @EnvironmentObject private var deleteData: DeleteDataModel
    @EnvironmentObject private var update: UpdateModel
    @Environment(\.openURL) private var openURL
    @EnvironmentObject private var reportIssue: ReportIssueModel
    @EnvironmentObject private var account: AccountModel
    @EnvironmentObject private var push: PushModel
    @EnvironmentObject private var handover: HandoverModel
    @State private var screen = AppScreen.home
    @AppStorage(Appearance.storageKey) private var appearanceKey = Appearance.light.rawValue
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        ZStack(alignment: .bottom) {
            shownScreen
            if screenshot == nil, let toast = pastCalls.shown.toast {
                Toast(text: toast.text, key: toast.id, shownFor: toast.shownFor, onGone: { pastCalls.toastGone(toast) })
            }
            if screenshot == nil, let toast = account.toast {
                Toast(text: toast.text, key: toast.key, shownFor: toast.shownFor, onGone: { account.toastGone(toast) })
            }
        }
        .onChange(of: call.onCallScreen) { _, open in
            if open {
                screen = .home
            }
        }
        .onChange(of: garage.shown.foundCar, initial: true) { _, found in
            guard let found else { return }
            screen = .car(found)
            garage.dismissScan()
        }
        .dynamicTypeSize(...TextSizeLimit.app)
        .preferredColorScheme(screenshot == nil ? appearance.scheme : nil)
    }

    private var appearance: Appearance {
        Appearance(rawValue: appearanceKey) ?? .light
    }

    private func choose(_ chosen: Appearance) {
        appearanceKey = chosen.rawValue
    }

    private func openStore(_ ask: UpdateAsk) {
        guard let store = URL(string: ask.storeUrl) else { return }
        openURL(store)
    }

    @ViewBuilder
    private var shownScreen: some View {
        if let fixed = screenshot.flatMap(FixedScreen.named) {
            fixed
        } else if call.onCallScreen {
            LiveCallScreen()
        } else if let ask = update.ask, ask.mustUpdate {
            UpdateScreen(onUpdate: { openStore(ask) })
        } else {
            ZStack(alignment: .bottom) {
                appScreen
                    .modifier(TakeCarCover(handover: handover, distanceSymbol: garage.distanceSymbol, callLive: call.live, onAdded: { screen = .car($0) }))
                    .safeAreaInset(edge: .top, spacing: 0) {
                        if call.live, let shown = call.shown {
                            CallBar(word: shown.word, startedAt: call.startedAt, onReturn: call.returnToCall)
                        }
                    }
                GarageOverlays(garage: garage, callLive: call.live, onJustCheck: call.justCheck)
                ReportIssueSheet(state: reportIssue.state, actions: reportActions)
                if call.heldStart != nil {
                    AiConsentSheet(onAgree: call.agreeToAi, onNotNow: call.notNow)
                }
                if let ask = update.ask {
                    UpdateSheet(onUpdate: { openStore(ask) }, onNotNow: update.notNow)
                }
            }
            .onChange(of: push.tappedCar) { _, car in
                guard let car else { return }
                screen = .car(car)
                push.tapOpened()
            }
            .onChange(of: garage.added) { _, added in
                if added != nil {
                    notifications.ask()
                }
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
                    check: carCheck.shown,
                    checkActions: checkActions,
                    callLive: call.live,
                    rateAsk: pastCalls.shown.rateAsk,
                    onRate: pastCalls.rate,
                    onBuildOfferClosed: garage.closeBuildOffer,
                    onCall: call.call,
                    onPick: { car in
                        guard !call.live else { return }
                        garage.select(car)
                    },
                    onAnotherCar: {
                        guard !call.live else { return }
                        garage.selectAnotherCar()
                    },
                    onGo: { screen = $0 }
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
                    vinCheck: { garage.vinCheck($0, for: car) },
                    onTypeVin: { garage.typeVin($0, for: car) },
                    buildSheet: garage.buildSheetActions(for: car, synced: account.shown.synced),
                    onMaintenance: { screen = .maintenance(car.id, .maintenance, back: .car(car.id)) },
                    onPhoto: { garage.savePhoto($0, for: car) },
                    onRemovePhoto: { garage.removePhoto(car) },
                    onCall: { callAbout(car) },
                    onAsk: { ask in
                        if !call.live {
                            garage.select(car)
                        }
                        call.callAbout(ask)
                    },
                    onRepairAnswer: { garage.answerRepair($0, $1, for: car) },
                    onLiveData: { screen = .liveData(back: .car(car.id)) },
                    onSwitch: { screen = .garage },
                    onDriveHistory: { screen = .driveHistory(car.id, back: .car(car.id)) },
                    onHealthHistory: { screen = .healthHistory(car.id) },
                    onGuides: { screen = .repairGuides(car.id) },
                    onOpenCode: { screen = .freezeFrame(car: car.id, code: $0.code) },
                    onCodes: { start in
                        codes.startNext(start)
                        screen = .codes(car.id)
                    },
                    onShareScan: { screen = .shareScan(car.id, back: .car(car.id)) },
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
        case let .maintenance(id, page, back):
            if let car = garage.shown.cars.first(where: { $0.id == id }) {
                MaintenancePages(car: car, page: page, garage: garage, synced: account.shown.synced, onPage: { screen = .maintenance(id, $0, back: back) }, onShare: { screen = .shareHistory(id, back: screen) }, onBack: { screen = back })
            } else {
                garageScreen
            }
        case let .liveData(back):
            LiveDataScreen(
                shown: live.shown,
                paused: live.paused,
                onFocus: live.choose,
                onPause: live.togglePause,
                onBack: { screen = back }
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
        case let .codes(id):
            if let car = garage.shown.cars.first(where: { $0.id == id }) {
                CodesScreen(
                    car: car,
                    step: codes.step,
                    onScan: codes.scan,
                    onClear: codes.askToClear,
                    onConfirm: codes.confirm,
                    onCancel: codes.cancel,
                    onOpenCode: { screen = .freezeFrame(car: id, code: $0.code) },
                    onShareScan: { screen = .shareScan(id, back: .codes(id)) },
                    onBack: { screen = .car(id) }
                )
                .onAppear { codes.show(car) }
                .onDisappear(perform: codes.leave)
            } else {
                garageScreen
            }
        case let .shareScan(id, back):
            if let car = garage.shown.cars.first(where: { $0.id == id }) {
                ShareScanScreen(car: car, distanceSymbol: garage.distanceSymbol, hasGuess: garage.hasGuessToShare(car), scan: { garage.sharedScan($0, for: car) }, pdfFile: garage.pdfFile, onBack: { screen = back })
            } else {
                garageScreen
            }
        case let .shareHistory(id, back):
            if let car = garage.shown.cars.first(where: { $0.id == id }) {
                ShareHistoryScreen(car: car, distanceSymbol: garage.distanceSymbol, history: { garage.sharedHistory($0, for: car) }, sharing: garage.historySharing, onGive: { screen = .giveCar(id, back: screen) }, onBack: { screen = back })
            } else {
                garageScreen
            }
        case let .giveCar(id, back):
            if let car = garage.shown.cars.first(where: { $0.id == id }) {
                GiveCarScreen(car: car, giving: handover.giving(id), synced: account.shown.synced, actions: handover.giveActions(id, onDelete: call.live ? nil : { delete(car) }), onBack: { screen = back })
            } else {
                garageScreen
            }
        case let .driveHistory(id, back):
            if let car = garage.shown.cars.first(where: { $0.id == id }) {
                DriveHistoryScreen(
                    shown: driveHistory.shown,
                    calendar: driveHistory.calendar,
                    onPickDay: driveHistory.pick,
                    onPickReading: driveHistory.pick,
                    onBack: { screen = back }
                )
                .onAppear { driveHistory.show(car) }
                .onDisappear(perform: driveHistory.leave)
            } else {
                garageScreen
            }
        case let .healthHistory(id):
            if let car = garage.shown.cars.first(where: { $0.id == id }), let history = car.healthHistory {
                HealthHistoryScreen(car: car.name, shown: history, callLive: call.live, onCall: { callAbout(car) }, onShare: { screen = .shareHistory(id, back: .healthHistory(id)) }, onBack: { screen = .car(id) })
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
        case let .addCar(back):
            AddCarScreen(
                distanceSymbol: garage.distanceSymbol,
                wrongFields: garage.wrongFields,
                onAdd: { screen = .car(garage.addByHand($0)) },
                onBack: { screen = back }
            )
        case .adapter:
            AdapterScreen(
                shown: garage.shown,
                actions: ScanActions(onStart: { garage.scan(for: nil) }, onPick: garage.use, onOpenAppSettings: garage.openAppSettings, onDismiss: garage.dismissScan),
                onForget: garage.disconnect,
                onBack: { screen = .home }
            )
        case .settings:
            SettingsScreen(
                account: account.shown,
                accountActions: account.actions,
                appearance: appearance,
                onChoose: choose,
                lastCall: pastCalls.shown.lastLine,
                onPastCalls: { screen = .pastCalls },
                helpImprove: helpImprove.on,
                onHelpImprove: helpImprove.choose,
                recallAlerts: push.recallAlerts,
                onRecallAlerts: push.chooseRecallAlerts,
                remembers: memory.remembers,
                onRemembers: memory.remember,
                onOpenMemory: { screen = .memory },
                deleteData: deleteData.state,
                onAskDeleteData: deleteData.ask,
                onDeleteData: deleteData.delete,
                onCloseDeleteData: deleteData.close,
                deleteUploads: helpImprove.deleteUploads,
                onAskDeleteUploads: helpImprove.ask,
                onDeleteUploads: helpImprove.delete,
                onCloseDeleteUploads: helpImprove.close,
                onReportIssue: reportIssue.open,
                onNotices: { screen = .notices },
                onBack: { screen = .home }
            )
            .onAppear(perform: account.refresh)
        case .notices:
            NoticesScreen(onBack: { screen = .settings })
        case .memory:
            MemoryScreen(
                shown: memory.shown,
                synced: account.shown.synced,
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
                    synced: account.shown.synced,
                    onCall: call.live ? call.returnToCall : call.call,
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

    private func callAbout(_ car: GarageShown.Car) {
        if !call.live {
            garage.select(car)
        }
        call.call()
    }

    private func delete(_ car: GarageShown.Car) {
        screen = .home
        garage.delete(car)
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
            synced: account.shown.synced,
            notificationsOff: notifications.denied,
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
            onAdd: { screen = .addCar(back: .garage) },
            onDisconnect: garage.disconnect,
            onOpenAdapter: { screen = .adapter },
            onShareLog: debugLog.share,
            onBack: { screen = .home }
        )
        .modifier(DebugLogSharing(debugLog: debugLog))
    }

    private var reportActions: ReportIssueActions {
        ReportIssueActions(
            onTalk: {
                reportIssue.close()
                call.callAbout(CallAsk.Companion.shared.reportIssue())
            },
            onType: reportIssue.type,
            onEdit: reportIssue.edit,
            onSend: reportIssue.send,
            onClose: reportIssue.close
        )
    }

    private var scanActions: ScanActions {
        ScanActions(onStart: { garage.scan(for: openCar) }, onPick: garage.pick, onOpenAppSettings: garage.openAppSettings, onDismiss: garage.dismissScan)
    }

    private var checkActions: CarCheckActions {
        CarCheckActions(
            onType: carCheck.type,
            onReason: carCheck.pick,
            onLookUp: carCheck.lookUp,
            onLookUpAgain: carCheck.lookUpAgain,
            onFixVin: carCheck.fixVin,
            onKeepVin: carCheck.keepVin,
            onReportsAgain: carCheck.askReportsAgain,
            onStartOver: carCheck.startOver,
            onOpenCar: { screen = .car($0) },
            onOpenAdapter: {
                carCheck.closeNotice()
                screen = .adapter
            },
            read: ScanActions(
                onStart: carCheck.read,
                onPick: garage.pick,
                onOpenAppSettings: garage.openAppSettings,
                onDismiss: {
                    garage.dismissScan()
                    carCheck.closeNotice()
                }
            )
        )
    }

    private var openCar: GarageShown.Car? {
        switch screen {
        case let .car(id), let .driveHistory(id, _), let .healthHistory(id):
            return garage.shown.cars.first { $0.id == id }
        default:
            return nil
        }
    }

    private var pastCallsScreen: some View {
        PastCallsScreen(
            calls: pastCalls.shown.calls,
            synced: account.shown.synced,
            onOpen: { screen = .transcript($0.id) },
            onDeleteAll: pastCalls.deleteAll,
            onBack: { screen = .settings }
        )
    }
}
