import Foundation
import OttoShared

struct CodeSighting: Identifiable {
    let code: String
    let firstSeen: Date
    let lastSeen: Date

    var id: String { code }
}

struct LoggedService: Identifiable {
    enum Done {
        case on(DateComponents)
        case about(Date)
    }

    let id: Int
    let item: String
    let done: Done
    let distance: Int?
    let symbol: String
}

extension CodeSighting {
    init(view: CodeSightingView) {
        self.init(code: view.code, firstSeen: Date(timeIntervalSince1970: view.firstSeenSeconds), lastSeen: Date(timeIntervalSince1970: view.lastSeenSeconds))
    }
}

extension LoggedService {
    static func all(_ views: [ServiceEntryView]) -> [LoggedService] {
        views.enumerated().map { index, view in
            LoggedService(id: index, item: view.item, done: done(view.done), distance: view.distance.map { Int($0.intValue) }, symbol: view.symbol)
        }
    }

    private static func done(_ done: DoneView) -> Done {
        if let on = done as? DoneOnView {
            return .on(DateComponents(year: Int(on.year), month: Int(on.month), day: Int(on.day)))
        }
        guard let about = done as? DoneAboutView else {
            preconditionFailure("no case for \(done)")
        }
        return .about(Date(timeIntervalSince1970: about.roughlySeconds))
    }
}
