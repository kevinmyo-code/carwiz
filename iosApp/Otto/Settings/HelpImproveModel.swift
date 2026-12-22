import Combine
import OttoShared

enum DeleteUploads: Equatable {
    case closed
    case asking(failed: Bool)
    case deleting
    case deleted
    case deletedWhenOnline
}

final class HelpImproveModel: ObservableObject {
    @Published private(set) var on: Bool
    @Published private(set) var deleteUploads = DeleteUploads.closed

    private let phone: OttoPhone

    init(phone: OttoPhone) {
        self.phone = phone
        on = phone.helpsImprove
    }

    func choose(_ chosen: Bool) {
        phone.helpImprove(on: chosen)
        CrashReports.collect(chosen)
        on = chosen
    }

    func ask() {
        if deleteUploads == .closed {
            deleteUploads = .asking(failed: false)
        }
    }

    func delete() {
        guard case .asking = deleteUploads else { return }
        deleteUploads = .deleting
        phone.deleteUploads { [weak self] outcome in
            self?.deleteUploads = HelpImproveModel.shown(outcome)
        }
    }

    func close() {
        if deleteUploads != .deleting {
            deleteUploads = .closed
        }
    }

    private static func shown(_ outcome: DeleteOutcome) -> DeleteUploads {
        if outcome == .deleted {
            return .deleted
        }
        if outcome == .servercopylater {
            return .deletedWhenOnline
        }
        return .asking(failed: true)
    }
}
