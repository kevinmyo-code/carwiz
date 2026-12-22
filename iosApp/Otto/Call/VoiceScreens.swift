import OttoShared
import SwiftUI

final class VoiceScreens: NSObject, PhoneScreens {
    private let call: CallModel
    private let garage: GarageModel
    private let hasCamera: Bool
    private let isCovered: () -> Bool
    private let show: (AppScreen) -> Bool
    private let returnToCall: () -> Void

    init(call: CallModel, garage: GarageModel, hasCamera: Bool, isCovered: @escaping () -> Bool, show: @escaping (AppScreen) -> Bool, returnToCall: @escaping () -> Void) {
        self.call = call
        self.garage = garage
        self.hasCamera = hasCamera
        self.isCovered = isCovered
        self.show = show
        self.returnToCall = returnToCall
    }

    var covered: Bool { isCovered() }

    func openHome() -> Bool { show(.home) }

    func openGarage() -> Bool { show(.garage) }

    func openAdapter() -> Bool { show(.adapter) }

    func openSettings() -> Bool { show(.settings) }

    func openMemory() -> Bool { show(.memory) }

    func openPastCalls() -> Bool { show(.pastCalls) }

    func openAddCar() -> Bool { show(.addCar(back: .garage)) }

    func openCar(car: String) -> Bool { show(.car(car)) }

    func openCodes(car: String) -> Bool { show(.codes(car)) }

    func openLiveData(car: String) -> Bool { show(.liveData(back: .car(car))) }

    func openDriveHistory(car: String) -> Bool { show(.driveHistory(car, back: .car(car))) }

    func openHealthHistory(car: String) -> Bool { show(.healthHistory(car)) }

    func openMaintenance(car: String) -> Bool { show(.maintenance(car, .maintenance, back: .car(car))) }

    func openLogbook(car: String) -> Bool { show(logbook(car)) }

    func openServiceIntervals(car: String) -> Bool { show(.maintenance(car, .intervals, back: .car(car))) }

    func openRepairGuides(car: String) -> Bool { show(.repairGuides(car)) }

    func openCarDetails(car: String) -> Bool { show(.editDetails(car, back: .car(car))) }

    func openRecalls(car: String) -> Bool { show(.check(car, .recalls)) }

    func openOwnTests(car: String) -> Bool { show(.check(car, .ownTests)) }

    func openLeakCheck(car: String) -> Bool { show(.check(car, .leaks)) }

    func openShareScan(car: String) -> Bool { show(.shareScan(car, back: .car(car))) }

    func openShareLogbook(car: String) -> Bool { show(.shareHistory(car, back: logbook(car))) }

    func takePhoto() -> Bool {
        guard hasCamera else { return false }
        returnToCall()
        call.photoAsked = .camera
        return true
    }

    func choosePhoto() {
        returnToCall()
        call.photoAsked = .library
    }

    func showChat() {
        returnToCall()
        call.chatOpen = true
    }

    func findAdapter() {
        _ = show(.adapter)
        if case .searching = garage.shown.scan { return }
        garage.scan(for: nil)
    }

    private func logbook(_ car: String) -> AppScreen { .maintenance(car, .logbook, back: .car(car)) }
}

struct AnswersVoice: ViewModifier {
    let screens: () -> VoiceScreens
    @EnvironmentObject private var call: CallModel
    @Environment(\.scenePhase) private var scenePhase

    func body(content: Content) -> some View {
        content
            .onChange(of: scenePhase, initial: true) { _, phase in
                if phase != .background {
                    call.attach(screens())
                } else {
                    call.detachScreens()
                }
            }
            .onDisappear { call.detachScreens() }
    }
}
