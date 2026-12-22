import OttoShared
import SwiftUI

struct AppPage: View {
    let screen: AppScreen
    let onGo: (AppScreen) -> Void
    let onBack: () -> Void
    @EnvironmentObject private var call: CallModel
    @EnvironmentObject private var memory: MemoryModel
    @EnvironmentObject private var garage: GarageModel
    @EnvironmentObject private var carCheck: CarCheckModel
    @EnvironmentObject private var live: LiveModel
    @EnvironmentObject private var codes: CodesModel
    @EnvironmentObject private var pastCalls: PastCallsModel
    @EnvironmentObject private var driveHistory: DriveHistoryModel
    @EnvironmentObject private var carChecks: OwnCarChecksModel
    @EnvironmentObject private var helpImprove: HelpImproveModel
    @EnvironmentObject private var notifications: NotificationAccess
    @EnvironmentObject private var debugLog: DebugLogModel
    @EnvironmentObject private var deleteData: DeleteDataModel
    @EnvironmentObject private var reportIssue: ReportIssueModel
    @EnvironmentObject private var account: AccountModel
    @EnvironmentObject private var push: PushModel
    @EnvironmentObject private var handover: HandoverModel
    @AppStorage(Appearance.storageKey) private var appearanceKey = Appearance.light.rawValue

    var body: some View {
        switch screen {
        case .home:
            if firstRun {
                FirstRunScreen(
                    callLive: call.live,
                    onCall: call.call,
                    onChat: call.chat,
                    onGarage: { onGo(.garage) },
                    onSettings: { onGo(.settings) }
                )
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
                    onGo: onGo
                )
            }
        case .garage:
            garageScreen
        case let .car(id):
            if let car = garage.shown.car(id) {
                CarScreen(
                    car: car,
                    scan: garage.shown.scan,
                    scanActions: scanActions,
                    callLive: call.live,
                    onRename: { garage.rename(car, to: $0) },
                    vinCheck: { garage.vinCheck($0, for: car) },
                    onTypeVin: { garage.typeVin($0, for: car) },
                    buildSheet: garage.buildSheetActions(for: car, synced: account.shown.synced),
                    onMaintenance: { onGo(.maintenance(car.id, .maintenance, back: .car(car.id))) },
                    onPhoto: { garage.savePhoto($0, for: car) },
                    onRemovePhoto: { garage.removePhoto(car) },
                    onCall: { callAbout(car) },
                    onAsk: { ask($0, about: car) },
                    onRepairAnswer: { garage.answerRepair($0, $1, for: car) },
                    onLiveData: { onGo(.liveData(back: .car(car.id))) },
                    onSwitch: { onGo(.garage) },
                    onDriveHistory: { onGo(.driveHistory(car.id, back: .car(car.id))) },
                    onHealthHistory: { onGo(.healthHistory(car.id)) },
                    onGuides: { onGo(.repairGuides(car.id)) },
                    onCheck: { onGo(.check(car.id, $0)) },
                    onEditDetails: { onGo(.editDetails(car.id, back: .car(car.id))) },
                    onOpenCode: { onGo(.check(car.id, .troubleCode($0.code))) },
                    onCodes: { start in
                        codes.startNext(start)
                        onGo(.codes(car.id))
                    },
                    onShareScan: { onGo(.shareScan(car.id, back: .car(car.id))) },
                    onBack: onBack
                )
            }
        case let .repairGuides(id):
            if let car = garage.shown.car(id) {
                RepairGuidesScreen(car: car, onOpen: { onGo(.repairGuide(car: id, guide: $0.id, back: screen)) }, onBack: onBack)
            }
        case let .repairGuide(id, guideId, _):
            if let car = garage.shown.car(id), let guide = car.guides.first(where: { $0.id == guideId }) {
                RepairGuideScreen(car: car, guide: guide, onBack: onBack)
            }
        case let .maintenance(id, page, back):
            if let car = garage.shown.car(id) {
                MaintenancePages(car: car, page: page, garage: garage, synced: account.shown.synced, onPage: { onGo(.maintenance(id, $0, back: back)) }, onShare: { onGo(.shareHistory(id, back: screen)) }, onBack: onBack)
            }
        case .liveData:
            LiveDataScreen(
                shown: live.shown,
                paused: live.paused,
                onFocus: live.choose,
                onPause: live.togglePause,
                onBack: onBack
            )
        case let .codes(id):
            if let car = garage.shown.car(id) {
                CodesScreen(
                    car: car,
                    step: codes.step,
                    onScan: codes.scan,
                    onClear: codes.askToClear,
                    onConfirm: codes.confirm,
                    onCancel: codes.cancel,
                    onOpenCode: { onGo(.check(id, .troubleCode($0.code))) },
                    onShareScan: { onGo(.shareScan(id, back: .codes(id))) },
                    onBack: onBack
                )
            }
        case let .shareScan(id, _):
            if let car = garage.shown.car(id) {
                ShareScanScreen(car: car, distanceSymbol: garage.distanceSymbol, hasGuess: garage.hasGuessToShare(car), scan: { garage.sharedScan($0, for: car) }, pdfFile: garage.pdfFile, onBack: onBack)
            }
        case let .shareHistory(id, _):
            if let car = garage.shown.car(id) {
                ShareHistoryScreen(car: car, distanceSymbol: garage.distanceSymbol, history: { garage.sharedHistory($0, for: car) }, sharing: garage.historySharing, onGive: { onGo(.giveCar(id, back: screen)) }, onBack: onBack)
            }
        case let .giveCar(id, _):
            if let car = garage.shown.car(id) {
                GiveCarScreen(car: car, giving: handover.giving(id), synced: account.shown.synced, actions: handover.giveActions(id, onDelete: call.live ? nil : { delete(car) }), onBack: onBack)
            }
        case let .driveHistory(id, _):
            if garage.shown.car(id) != nil {
                DriveHistoryScreen(
                    shown: driveHistory.shown,
                    calendar: driveHistory.calendar,
                    onPickDay: driveHistory.pick,
                    onPickReading: driveHistory.pick,
                    onBack: onBack
                )
            }
        case let .healthHistory(id):
            if let car = garage.shown.car(id), let history = car.healthHistory {
                HealthHistoryScreen(car: car.name, shown: history, callLive: call.live, onCall: { callAbout(car) }, onShare: { onGo(.shareHistory(id, back: screen)) }, onBack: onBack)
            }
        case let .check(id, check):
            if let car = garage.shown.car(id) {
                CarCheckPage(check: check, car: car, onAsk: call.live ? nil : { ask($0, about: car) }, onGo: onGo, onBack: onBack)
            }
        case let .editDetails(id, back):
            if let car = garage.shown.car(id) {
                EditDetailsScreen(
                    car: car,
                    start: garage.details(of: car),
                    distanceSymbol: garage.distanceSymbol,
                    wrongFields: garage.wrongDetails,
                    onSave: { start, details in
                        garage.saveDetails(details, start: start, for: car)
                        if case .check(_, .recalls) = back {
                            onGo(back)
                        } else {
                            onGo(.car(id))
                        }
                    },
                    onBack: onBack
                )
            }
        case .addCar:
            AddCarScreen(
                distanceSymbol: garage.distanceSymbol,
                wrongFields: garage.wrongFields,
                onAdd: { onGo(.car(garage.addByHand($0))) },
                onBack: onBack
            )
        case .adapter:
            AdapterScreen(
                shown: garage.shown,
                port: carChecks.port(homeCar),
                actions: ScanActions(onStart: { garage.scan(for: nil) }, onPick: garage.use, onOpenAppSettings: garage.openAppSettings, onDismiss: garage.dismissScan),
                onForget: garage.disconnect,
                onBack: onBack
            )
        case .settings:
            SettingsScreen(
                account: account.shown,
                accountActions: account.actions,
                appearance: Appearance(rawValue: appearanceKey) ?? .light,
                onChoose: { appearanceKey = $0.rawValue },
                lastCall: pastCalls.shown.lastLine,
                onPastCalls: { onGo(.pastCalls) },
                helpImprove: helpImprove.on,
                onHelpImprove: helpImprove.choose,
                recallAlerts: push.recallAlerts,
                onRecallAlerts: push.chooseRecallAlerts,
                carAlerts: push.carAlerts,
                onCarAlerts: push.chooseCarAlerts,
                remembers: memory.remembers,
                onRemembers: memory.remember,
                onOpenMemory: { onGo(.memory) },
                deleteData: deleteData.state,
                onAskDeleteData: deleteData.ask,
                onDeleteData: deleteData.delete,
                onCloseDeleteData: deleteData.close,
                deleteUploads: helpImprove.deleteUploads,
                onAskDeleteUploads: helpImprove.ask,
                onDeleteUploads: helpImprove.delete,
                onCloseDeleteUploads: helpImprove.close,
                onReportIssue: reportIssue.open,
                onNotices: { onGo(.notices) },
                onBack: onBack
            )
        case .notices:
            NoticesScreen(onBack: onBack)
        case .memory:
            MemoryScreen(
                shown: memory.shown,
                cars: garage.shown.cars.map { RememberedCar(id: $0.id, name: $0.name) },
                synced: account.shown.synced,
                savedShownFor: garage.toastShownFor,
                actions: memory.actions,
                onBack: onBack
            )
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
                        onGo(.pastCalls)
                    },
                    onBack: onBack
                )
            }
        }
    }

    private func callAbout(_ car: GarageShown.Car) {
        if !call.live {
            garage.select(car)
        }
        call.call()
    }

    private func ask(_ ask: CallAsk, about car: GarageShown.Car) {
        if !call.live {
            garage.select(car)
        }
        call.callAbout(ask)
    }

    private var homeCar: GarageShown.Car? {
        guard case let .own(car) = garage.shown.home else { return nil }
        return car
    }

    private func delete(_ car: GarageShown.Car) {
        onGo(.home)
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
                onGo(.car(car.id))
            },
            onEditDetails: { onGo(.editDetails($0.id, back: .garage)) },
            onAnotherCar: {
                garage.selectAnotherCar()
                onGo(.home)
            },
            onDelete: garage.delete,
            onAdd: { onGo(.addCar(back: .garage)) },
            onDisconnect: garage.disconnect,
            onOpenAdapter: { onGo(.adapter) },
            onShareLog: debugLog.share,
            onBack: onBack
        )
        .modifier(DebugLogSharing(debugLog: debugLog))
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
            onOpenCar: { onGo(.car($0)) },
            onOpenAdapter: {
                carCheck.closeNotice()
                onGo(.adapter)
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
            return garage.shown.car(id)
        default:
            return nil
        }
    }

    private var pastCallsScreen: some View {
        PastCallsScreen(
            calls: pastCalls.shown.calls,
            synced: account.shown.synced,
            onOpen: { onGo(.transcript($0.id)) },
            onDeleteAll: pastCalls.deleteAll,
            onBack: onBack
        )
    }
}
