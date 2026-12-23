import SwiftUI

struct PageModels: ViewModifier {
    let onShow: PageVisit?
    @EnvironmentObject private var garage: GarageModel
    @EnvironmentObject private var live: LiveModel
    @EnvironmentObject private var codes: CodesModel
    @EnvironmentObject private var driveHistory: DriveHistoryModel
    @EnvironmentObject private var memory: MemoryModel
    @EnvironmentObject private var account: AccountModel
    @EnvironmentObject private var homeWarmUp: HomeWarmUpModel
    @Environment(\.scenePhase) private var scenePhase
    @State private var open: AppScreen?

    func body(content: Content) -> some View {
        content
            .onChange(of: onShow?.id, initial: true) { turn(to: onShow?.screen) }
            .onChange(of: scenePhase) { _, phase in
                guard case .liveData = open else { return }
                if phase == .background {
                    live.leave()
                } else {
                    live.show()
                }
            }
            .onDisappear { turn(to: nil) }
    }

    private func turn(to next: AppScreen?) {
        if let open {
            leave(open)
        }
        open = next
        if let next {
            show(next)
        }
    }

    private func leave(_ screen: AppScreen) {
        switch screen {
        case .liveData: live.leave()
        case .codes: codes.leave()
        case .driveHistory: driveHistory.leave()
        case .freezeFrame: driveHistory.leaveTrend()
        case .memory: memory.leave()
        default: break
        }
    }

    private func show(_ screen: AppScreen) {
        switch screen {
        case .home: homeWarmUp.homeShown()
        case .liveData: live.show()
        case .settings: account.refresh()
        case .memory: memory.show()
        case let .codes(id):
            if let car = garage.shown.car(id) {
                codes.show(car)
            }
        case let .driveHistory(id, _):
            if let car = garage.shown.car(id) {
                driveHistory.show(car)
            }
        case let .freezeFrame(id, code):
            if let car = garage.shown.car(id) {
                driveHistory.showTrend(car, code: code)
            }
        default: break
        }
    }
}
