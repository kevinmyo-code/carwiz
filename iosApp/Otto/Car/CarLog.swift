import Foundation
import OttoShared

struct CodeSighting: Identifiable {
    let code: String
    let meaning: String
    let lastSeen: Date

    var id: String { code }
}

struct LoggedService: Identifiable, Equatable {
    enum Work: Equatable {
        case listed(String)
        case described(String)
    }

    enum Done: Equatable {
        case on(DateComponents)
        case about(Date)

        var day: Date {
            switch self {
            case let .on(parts):
                guard let date = Calendar.gregorian.date(from: parts) else {
                    preconditionFailure("no date for \(parts)")
                }
                return date
            case let .about(roughly):
                return roughly
            }
        }
    }

    struct Stored: Equatable {
        let name: String
        let addedOnCall: Bool
        let source: StoredEntryView?
    }

    struct Details: Equatable {
        var costCents: Int64?
        var doneBy: String?
        var note: String?

        var isEmpty: Bool {
            costCents == nil && doneBy == nil && note == nil
        }
    }

    let id: Int
    let work: Work
    let done: Done
    let distance: Int?
    let symbol: String
    var stored: Stored?
    var details = Details()
}

struct DueService: Identifiable {
    enum State {
        case overdue
        case dueSoon
        case notDue
        case milesNotKnown
    }

    let item: String
    let state: State
    let distance: Int?
    let symbol: String
    let days: Int?
    let months: Int?

    var id: String { item }
}

struct IntervalEntry: Identifiable {
    let item: String
    var every: String
    var orEvery: String

    var id: String { item }
}

struct Maintenance {
    enum Summary {
        case noRecords
        case logged(overdue: Int, dueSoon: Int, next: DueService)
    }

    let log: [LoggedService]
    let logbook: Logbook
    let due: [DueService]
    let noRecord: [String]
    let summary: Summary
    let intervals: [IntervalEntry]
    let mileageNow: String
    var fixProblems: [FixProblem] = []

    func entry(named name: String) -> LoggedService? {
        log.first { $0.stored?.name == name }
    }

    static let empty = Maintenance(log: [], logbook: .empty, due: [], noRecord: [], summary: .noRecords, intervals: [], mileageNow: "")
}

extension CodeSighting {
    init(view: CodeSightingView) {
        self.init(code: view.code, meaning: CarCodes.meaning(view.meaning), lastSeen: Date(timeIntervalSince1970: view.lastSeenSeconds))
    }
}

extension LoggedService {
    static func all(_ views: [ServiceEntryView]) -> [LoggedService] {
        views.enumerated().map { index, view in
            of(view, id: index)
        }
    }

    static func of(_ view: ServiceEntryView, id: Int) -> LoggedService {
        LoggedService(
            id: id,
            work: work(view.work),
            done: done(view.done),
            distance: view.distance.map { Int($0.intValue) },
            symbol: view.symbol,
            stored: view.stored.map(stored),
            details: Details(costCents: view.costCents?.int64Value, doneBy: view.doneBy, note: view.note)
        )
    }

    private static func stored(_ stored: StoredEntryView) -> Stored {
        Stored(name: stored.name, addedOnCall: stored.addedOnCall, source: stored)
    }

    private static func work(_ work: WorkView) -> Work {
        if let listed = work as? ListedWorkView {
            return .listed(listed.key)
        }
        guard let described = work as? DescribedWorkView else {
            preconditionFailure("no case for \(work)")
        }
        return .described(described.text)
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

extension DueService {
    init(view: ServiceDueView) {
        self.init(item: view.item, state: DueService.state(view.state), distance: view.distance.map { Int($0.intValue) }, symbol: view.symbol, days: view.days.map { Int($0.intValue) }, months: view.months.map { Int($0.intValue) })
    }

    private static func state(_ state: DueStateView) -> State {
        if state is OverdueStateView {
            return .overdue
        }
        if state is DueSoonStateView {
            return .dueSoon
        }
        if state is NotDueStateView {
            return .notDue
        }
        guard state is MilesNotKnownStateView else {
            preconditionFailure("no case for \(state)")
        }
        return .milesNotKnown
    }
}

extension Maintenance {
    init(view: MaintenanceView) {
        self.init(log: LoggedService.all(view.log), logbook: Logbook(view: view.logbook), due: view.due.map(DueService.init(view:)), noRecord: view.noRecord, summary: Maintenance.summary(view.summary), intervals: view.intervals.map { IntervalEntry(item: $0.item, every: $0.every, orEvery: $0.orEvery) }, mileageNow: view.mileageNow, fixProblems: view.fixProblems.map(FixProblem.init(view:)))
    }

    private static func summary(_ summary: MaintenanceSummaryView) -> Summary {
        if let logged = summary as? LoggedSummaryView {
            return .logged(overdue: Int(logged.overdue), dueSoon: Int(logged.dueSoon), next: DueService(view: logged.next))
        }
        guard summary is NoRecordsView else {
            preconditionFailure("no case for \(summary)")
        }
        return .noRecords
    }
}
