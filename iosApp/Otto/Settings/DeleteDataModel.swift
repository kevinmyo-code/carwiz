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
        phone.askWhetherAccountKeepsCopy { [weak self] accountKeepsCopy in
            guard let self, self.state == .closed else { return }
            self.state = .asking(accountKeepsCopy: accountKeepsCopy.boolValue)
        }
    }

    func delete() {
        guard case let .asking(accountKeepsCopy, _) = state else { return }
        state = .deleting(accountKeepsCopy: accountKeepsCopy)
        phone.deleteMyData { [weak self] outcome, accountKeepsCopy in
            self?.show(outcome, accountKeepsCopy: accountKeepsCopy.boolValue)
        }
    }

    func close() {
        if case .deleting = state { return }
        state = .closed
    }

    private func show(_ outcome: DataDeletionOutcome, accountKeepsCopy: Bool) {
        switch outcome {
        case DataDeletionOutcome.deleted: state = .deleted(.everywhere, accountKeepsCopy: accountKeepsCopy)
        case DataDeletionOutcome.deletedoldtokenkept: state = .deleted(.everywhereOldTokenKept, accountKeepsCopy: accountKeepsCopy)
        case DataDeletionOutcome.deletedonphone: state = .deleted(.onPhone, accountKeepsCopy: accountKeepsCopy)
        case DataDeletionOutcome.callrunning: state = .asking(accountKeepsCopy: accountKeepsCopy, .callRunning)
        case DataDeletionOutcome.tokenunreadable: state = .asking(accountKeepsCopy: accountKeepsCopy, .tokenUnreadable)
        case DataDeletionOutcome.servernotreached: state = .asking(accountKeepsCopy: accountKeepsCopy, .serverNotReached)
        case DataDeletionOutcome.phonenotcleared: state = .asking(accountKeepsCopy: accountKeepsCopy, .phoneNotCleared)
        case DataDeletionOutcome.phoneonlynotcleared: state = .asking(accountKeepsCopy: accountKeepsCopy, .phoneOnlyNotCleared)
        default: preconditionFailure("no sheet for \(outcome)")
        }
    }
}
