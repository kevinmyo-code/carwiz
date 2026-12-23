import OttoShared
import SwiftUI
import UIKit
import UserNotifications

@main
struct OttoApp: App {
    @UIApplicationDelegateAdaptor private var pushDelegate: PushDelegate
    @Environment(\.scenePhase) private var scenePhase
    @StateObject private var call: CallModel
    @StateObject private var memory: MemoryModel
    @StateObject private var garage: GarageModel
    @StateObject private var carCheck: CarCheckModel
    @StateObject private var live: LiveModel
    @StateObject private var codes: CodesModel
    @StateObject private var cars3d: Cars3dModel
    @StateObject private var carWalk: CarWalkModel
    @StateObject private var pastCalls: PastCallsModel
    @StateObject private var driveHistory: DriveHistoryModel
    @StateObject private var homeWarmUp: HomeWarmUpModel
    @StateObject private var helpImprove: HelpImproveModel
    @StateObject private var notifications: NotificationAccess
    private let notificationPresenter: NotificationPresenter
    @StateObject private var debugLog: DebugLogModel
    @StateObject private var deleteData: DeleteDataModel
    @StateObject private var update: UpdateModel
    @StateObject private var reportIssue: ReportIssueModel
    @StateObject private var account: AccountModel
    @StateObject private var push: PushModel
    @StateObject private var handover: HandoverModel
    @StateObject private var ottoVoice: OttoVoiceModel
    @StateObject private var carChecks: OwnCarChecksModel
    private let phone: OttoPhone

    init() {
        let presenter = NotificationPresenter()
        UNUserNotificationCenter.current().delegate = presenter
        notificationPresenter = presenter
        let notifications = NotificationAccess()
        let phone = OttoPhone(
            backendUrl: OttoApp.backendUrl,
            tokens: KeychainTokenStore(),
            onnx: OrtModels(),
            notifications: notifications,
            alerts: DriveAlertNotifications(),
            signIn: PhoneSignIn(),
            cipher: CryptoKitCipher()
        )
        self.phone = phone
        CrashReports.start(collecting: phone.helpsImprove)
        _notifications = StateObject(wrappedValue: notifications)
        _call = StateObject(wrappedValue: CallModel(phone: phone))
        _memory = StateObject(wrappedValue: MemoryModel(phone: phone))
        _garage = StateObject(wrappedValue: GarageModel(phone: phone))
        _carCheck = StateObject(wrappedValue: CarCheckModel(phone: phone))
        _live = StateObject(wrappedValue: LiveModel(phone: phone))
        _codes = StateObject(wrappedValue: CodesModel(phone: phone))
        _cars3d = StateObject(wrappedValue: Cars3dModel(phone: phone))
        _carWalk = StateObject(wrappedValue: CarWalkModel(phone: phone))
        _pastCalls = StateObject(wrappedValue: PastCallsModel(phone: phone))
        _driveHistory = StateObject(wrappedValue: DriveHistoryModel(phone: phone))
        _homeWarmUp = StateObject(wrappedValue: HomeWarmUpModel(phone: phone))
        _helpImprove = StateObject(wrappedValue: HelpImproveModel(phone: phone))
        _debugLog = StateObject(wrappedValue: DebugLogModel(phone: phone))
        _deleteData = StateObject(wrappedValue: DeleteDataModel(phone: phone))
        _update = StateObject(wrappedValue: UpdateModel(phone: phone))
        _reportIssue = StateObject(wrappedValue: ReportIssueModel(phone: phone))
        _account = StateObject(wrappedValue: AccountModel(phone: phone))
        _push = StateObject(wrappedValue: PushModel(phone: phone))
        _handover = StateObject(wrappedValue: HandoverModel(phone: phone))
        _ottoVoice = StateObject(wrappedValue: OttoVoiceModel(phone: phone))
        _carChecks = StateObject(wrappedValue: OwnCarChecksModel(phone: phone))
    }

    var body: some Scene {
        WindowGroup {
            RootView(screenshot: UserDefaults.standard.string(forKey: "OttoScreen"))
                .environmentObject(call)
                .environmentObject(memory)
                .environmentObject(garage)
                .environmentObject(carCheck)
                .environmentObject(live)
                .environmentObject(codes)
                .environmentObject(cars3d)
                .environmentObject(carWalk)
                .environmentObject(pastCalls)
                .environmentObject(driveHistory)
                .environmentObject(homeWarmUp)
                .environmentObject(helpImprove)
                .environmentObject(notifications)
                .environmentObject(debugLog)
                .environmentObject(deleteData)
                .environmentObject(update)
                .environmentObject(reportIssue)
                .environmentObject(account)
                .environmentObject(push)
                .environmentObject(handover)
                .environmentObject(carChecks)
                .onOpenURL { url in
                    if !handover.opened(url) {
                        GoogleAccountSignIn.handle(url)
                    }
                }
                .environmentObject(ottoVoice)
                .onAppear {
                    pushDelegate.attach(push)
                    phone.voiceSettings.attach(settings: VoiceSettings(push: push, helpImprove: helpImprove, memory: memory, ottoVoice: ottoVoice))
                    notificationPresenter.onTap = push.tapped
                }
        }
        .onChange(of: scenePhase, initial: true) { _, phase in
            phone.garage.shown(on: phase != .background && UIApplication.shared.applicationState != .background)
            if phase == .active {
                notifications.refresh()
                phone.car3d.resumeBuilds()
            }
        }
    }

    private static var backendUrl: String {
        Bundle.main.object(forInfoDictionaryKey: "OttoBackendURL") as? String ?? ""
    }
}
