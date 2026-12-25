import Combine
import OttoShared

struct ReportDraft: Equatable {
    var type = FeedbackType.problem
    var text = ""

    var report: Feedback? {
        TypedReports.Companion.shared.of(type: type, text: text)
    }
}

enum IssueReport: Equatable {
    case closed
    case choosing
    case writing(ReportDraft, failed: Bool)
    case sending(ReportDraft)
    case sent
    case saved
}

final class ReportIssueModel: ObservableObject {
    @Published private(set) var state = IssueReport.closed

    private let phone: OttoPhone

    init(phone: OttoPhone) {
        self.phone = phone
    }

    func open() {
        if state == .closed {
            state = .choosing
        }
    }

    func type() {
        if state == .choosing {
            state = .writing(ReportDraft(), failed: false)
        }
    }

    func edit(_ draft: ReportDraft) {
        if case let .writing(_, failed) = state {
            state = .writing(draft, failed: failed)
        }
    }

    func send() {
        guard case let .writing(draft, _) = state, let report = draft.report else { return }
        state = .sending(draft)
        phone.sendReport(report: report) { [weak self] ended in
            switch ended {
            case ReportState.sent: self?.state = .sent
            case ReportState.saved: self?.state = .saved
            default: self?.state = .writing(draft, failed: true)
            }
        }
    }

    func close() {
        if case .sending = state { return }
        state = .closed
    }
}
