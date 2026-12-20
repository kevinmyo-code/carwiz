import OttoShared

enum BmwCodes {
    case read([Row])
    case notRead(Problem)

    enum Problem: String {
        case adapterCannotAddress = "AdapterCannotAddress"
        case dmeSilent = "DmeSilent"
        case dmeRefused = "DmeRefused"
        case notRead = "NotRead"
    }

    enum Meaning {
        case listed(text: String, bulletin: String)
        case unlisted
    }

    struct Row {
        let code: String
        let failingNow: Bool
        let meaning: Meaning
    }
}

extension BmwCodes {
    init(view: BmwCodesView) {
        if let read = view as? BmwCodesReadView {
            self = .read(read.rows.map { Row(code: $0.code, failingNow: $0.failingNow, meaning: BmwCodes.meaning($0.meaning)) })
            return
        }
        guard let notRead = view as? BmwCodesNotReadView else {
            preconditionFailure("no case for \(view)")
        }
        guard let problem = Problem(rawValue: notRead.problem) else {
            preconditionFailure("no BMW codes problem named \(notRead.problem)")
        }
        self = .notRead(problem)
    }

    private static func meaning(_ view: BmwMeaningView) -> Meaning {
        if let listed = view as? BmwListedMeaningView {
            return .listed(text: listed.text, bulletin: listed.bulletin)
        }
        guard view is BmwUnlistedMeaningView else {
            preconditionFailure("no case for \(view)")
        }
        return .unlisted
    }
}
