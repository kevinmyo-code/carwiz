import OttoShared
import SwiftUI

@main
struct OttoApp: App {
    @UIApplicationDelegateAdaptor private var pushDelegate: PushDelegate
    @Environment(\.scenePhase) private var scenePhase
    @StateObject private var call: CallModel
    @StateObject private var memory: MemoryModel
    @StateObject private var garage: GarageModel
    @StateObject private var live: LiveModel
    @StateObject private var codes: CodesModel
    @StateObject private var pastCalls: PastCallsModel
    @StateObject private var driveHistory: DriveHistoryModel
    @StateObject private var homeWarmUp: HomeWarmUpModel
    @StateObject private var helpImprove: HelpImproveModel
    @StateObject private var update: UpdateModel
    @StateObject private var reportIssue: ReportIssueModel
    @StateObject private var account: AccountModel
    @StateObject private var push: PushModel
    private let phone: OttoPhone

    init() {
        let phone = OttoPhone(backendUrl: OttoApp.backendUrl, tokens: KeychainTokenStore(), onnx: OrtModels(), signIn: PhoneSignIn())
        self.phone = phone
        CrashReports.start(collecting: phone.helpsImprove)
        _call = StateObject(wrappedValue: CallModel(phone: phone))
        _memory = StateObject(wrappedValue: MemoryModel(phone: phone))
        _garage = StateObject(wrappedValue: GarageModel(phone: phone))
        _live = StateObject(wrappedValue: LiveModel(phone: phone))
        _codes = StateObject(wrappedValue: CodesModel(phone: phone))
        _pastCalls = StateObject(wrappedValue: PastCallsModel(phone: phone))
        _driveHistory = StateObject(wrappedValue: DriveHistoryModel(phone: phone))
        _homeWarmUp = StateObject(wrappedValue: HomeWarmUpModel(phone: phone))
        _helpImprove = StateObject(wrappedValue: HelpImproveModel(phone: phone))
        _update = StateObject(wrappedValue: UpdateModel(phone: phone))
        _reportIssue = StateObject(wrappedValue: ReportIssueModel(phone: phone))
        _account = StateObject(wrappedValue: AccountModel(phone: phone))
        _push = StateObject(wrappedValue: PushModel(phone: phone))
    }

    var body: some Scene {
        WindowGroup {
            RootView(screenshot: UserDefaults.standard.string(forKey: "OttoScreen"))
                .environmentObject(call)
                .environmentObject(memory)
                .environmentObject(garage)
                .environmentObject(live)
                .environmentObject(codes)
                .environmentObject(pastCalls)
                .environmentObject(driveHistory)
                .environmentObject(homeWarmUp)
                .environmentObject(helpImprove)
                .environmentObject(update)
                .environmentObject(reportIssue)
                .environmentObject(account)
                .onOpenURL(perform: GoogleAccountSignIn.handle)
                .environmentObject(push)
                .onAppear { pushDelegate.attach(push) }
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
    indirect case maintenance(String, MaintenancePage, back: AppScreen)
    indirect case liveData(back: AppScreen)
    case codes(String)
    indirect case driveHistory(String, back: AppScreen)
    case repairGuides(String)
    case repairGuide(car: String, guide: String)
    case freezeFrame(car: String, code: String)
    indirect case addCar(back: AppScreen)
    case adapter
    case settings
    case memory
    case notices
    case pastCalls
    case transcript(String)
}
