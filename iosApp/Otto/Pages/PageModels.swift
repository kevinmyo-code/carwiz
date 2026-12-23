import SwiftUI

struct PageModels: ViewModifier {
    let onShow: PageVisit?
    @EnvironmentObject private var garage: GarageModel
    @EnvironmentObject private var live: LiveModel
    @EnvironmentObject private var codes: CodesModel
    @EnvironmentObject private var cars3d: Cars3dModel
    @EnvironmentObject private var carWalk: CarWalkModel
    @EnvironmentObject private var driveHistory: DriveHistoryModel
    @EnvironmentObject private var carChecks: OwnCarChecksModel
    @EnvironmentObject private var memory: MemoryModel
    @EnvironmentObject private var account: AccountModel
    @EnvironmentObject private var homeWarmUp: HomeWarmUpModel
    @Environment(\.scenePhase) private var scenePhase
    @State private var open: AppScreen?

    func body(content: Content) -> some View {
        content
            .onChange(of: onShow?.id, initial: true) { turn(to: onShow?.screen) }
            .onChange(of: scenePhase) { _, phase in
                carChecks.inFront(phase != .background)
                if phase == .background {
                    carWalk.finish()
                }
                switch open {
                case .home, .car:
                    if phase == .active {
                        homeWarmUp.homeShown()
                    }
                case .liveData:
                    if phase == .background {
                        live.leave()
                    } else {
                        live.show()
                    }
                default: break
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
        case .carWalk: carWalk.leave()
        case .driveHistory: driveHistory.leave()
        case .check:
            carChecks.leave()
            driveHistory.leaveTrend()
        case .memory: memory.leave()
        default: break
        }
    }

    private func show(_ screen: AppScreen) {
        switch screen {
        case .home, .car: homeWarmUp.homeShown()
        case .liveData: live.show()
        case .settings: account.refresh()
        case .memory: memory.show()
        case let .car3d(id): cars3d.show(id)
        case let .carWalk(id):
            cars3d.show(id)
            carWalk.show(id)
        case let .codes(id):
            cars3d.show(id)
            if let car = garage.shown.car(id) {
                codes.show(car)
            }
        case let .driveHistory(id):
            if let car = garage.shown.car(id) {
                driveHistory.show(car)
            }
        case let .check(id, check):
            if let car = garage.shown.car(id) {
                show(check, of: car)
            }
        default: break
        }
    }

    private func show(_ check: AppScreen.Check, of car: GarageShown.Car) {
        switch check {
        case .recalls: carChecks.showRecalls(car)
        case .ownTests: carChecks.showOwnTests(car)
        case .leaks, .leakPlaces: break
        case let .troubleCode(code):
            carChecks.showCodeFacts(car, code: code)
            driveHistory.showTrend(car, code: code)
        }
    }
}
