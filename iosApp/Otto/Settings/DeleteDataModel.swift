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
    case asking(accountKeepsCopy: Bool, Problem? = nil)
    case deleting(accountKeepsCopy: Bool)
    case deleted(End, accountKeepsCopy: Bool)
}

final class DeleteDataModel: ObservableObject {
    @Published private(set) var state = DeleteData.closed

    private let phone: OttoPhone

    init(phone: OttoPhone) {
        self.phone = phone
    }

    func ask() {
        if state == .closed {
            state = .asking(accountKeepsCopy: phone.accountKeepsCopy)
        }
    }

    func delete() {
        guard case .asking = state else { return }
        let accountKept = phone.accountKeepsCopy
        state = .deleting(accountKeepsCopy: accountKept)
        phone.deleteMyData { [weak self] outcome in
            self?.show(outcome, accountKept: accountKept)
        }
    }

    func close() {
        if case .deleting = state { return }
        state = .closed
    }

    private func show(_ outcome: DataDeletionOutcome, accountKept: Bool) {
        switch outcome {
        case DataDeletionOutcome.deleted: state = .deleted(.everywhere, accountKeepsCopy: accountKept)
        case DataDeletionOutcome.deletedoldtokenkept: state = .deleted(.everywhereOldTokenKept, accountKeepsCopy: accountKept)
        case DataDeletionOutcome.deletedonphone: state = .deleted(.onPhone, accountKeepsCopy: accountKept)
        case DataDeletionOutcome.callrunning: askAgain(.callRunning)
        case DataDeletionOutcome.tokenunreadable: askAgain(.tokenUnreadable)
        case DataDeletionOutcome.servernotreached: askAgain(.serverNotReached)
        case DataDeletionOutcome.phonenotcleared: askAgain(.phoneNotCleared)
        case DataDeletionOutcome.phoneonlynotcleared: askAgain(.phoneOnlyNotCleared)
        default: preconditionFailure("no sheet for \(outcome)")
        }
    }

    private func askAgain(_ problem: DeleteData.Problem) {
        state = .asking(accountKeepsCopy: phone.accountKeepsCopy, problem)
    }
}
