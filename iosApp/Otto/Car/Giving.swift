import Foundation
import OttoShared

struct Giving {
    enum State: Equatable {
        case waiting(address: String, until: Date)
        case taken
        case received
        case notSent
    }

    enum Failure {
        case tooMany
        case noAnswer
    }

    let car: String
    var state: State?
    var busy = true
    var failed: Failure?
}

extension Giving {
    init(view: GivingView) {
        self.init(
            car: view.car,
            state: view.state.map(Giving.state),
            busy: view.busy,
            failed: view.failed.map { $0 == "TooMany" ? .tooMany : .noAnswer }
        )
    }

    private static func state(_ view: GiveStateView) -> State {
        if let waiting = view as? GiveWaitingView {
            return .waiting(address: waiting.address, until: Date(timeIntervalSince1970: waiting.untilSeconds))
        }
        if view is GiveTakenView {
            return .taken
        }
        if view is GiveReceivedView {
            return .received
        }
        guard view is GiveNotSentView else {
            preconditionFailure("no case for \(view)")
        }
        return .notSent
    }
}
