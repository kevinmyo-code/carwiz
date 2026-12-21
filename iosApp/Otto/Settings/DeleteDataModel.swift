import Combine
import OttoShared

enum DeleteData: Equatable {
    enum Problem {
        case callRunning
        case tokenUnreadable
        case serverNotReached
        case phoneNotCleared
        case phoneOnlyNotCleared
    }

    enum End {
        case everywhere
        case everywhereOldTokenKept
        case onPhone
    }

    case closed
    case asking(Problem?)
    case deleting
    case deleted(End)
}

final class DeleteDataModel: ObservableObject {
    @Published private(set) var state = DeleteData.closed

    private let phone: OttoPhone

    init(phone: OttoPhone) {
        self.phone = phone
    }

    func ask() {
        if state == .closed {
            state = .asking(nil)
        }
    }

    func delete() {
        guard case .asking = state else { return }
        state = .deleting
        phone.deleteMyData { [weak self] outcome in
            self?.state = DeleteDataModel.shown(outcome)
        }
    }

    func close() {
        if state != .deleting {
            state = .closed
        }
    }

    private static func shown(_ outcome: DataDeletionOutcome) -> DeleteData {
        switch outcome {
        case DataDeletionOutcome.deleted: return .deleted(.everywhere)
        case DataDeletionOutcome.deletedoldtokenkept: return .deleted(.everywhereOldTokenKept)
        case DataDeletionOutcome.deletedonphone: return .deleted(.onPhone)
        case DataDeletionOutcome.callrunning: return .asking(.callRunning)
        case DataDeletionOutcome.tokenunreadable: return .asking(.tokenUnreadable)
        case DataDeletionOutcome.servernotreached: return .asking(.serverNotReached)
        case DataDeletionOutcome.phonenotcleared: return .asking(.phoneNotCleared)
        case DataDeletionOutcome.phoneonlynotcleared: return .asking(.phoneOnlyNotCleared)
        default: preconditionFailure("no sheet for \(outcome)")
        }
    }
}
