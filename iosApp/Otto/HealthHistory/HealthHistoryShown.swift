import Foundation
import OttoShared

struct HealthHistoryShown {
    struct Window {
        let from: Date
        let savedSince: Date?
    }

    enum Headline {
        case noCodes(since: Date)
        case codesOn(count: Int, since: Date?)
        case engineLight
        case incomplete
    }

    struct Note {
        enum Finding {
            case allClear
            case stillChecking(ready: Int, supported: Int)
            case noMonitors
            case codesFound
            case engineLight
            case notAllRead
            case cleared(confirmed: Bool)
        }

        let at: Date
        let finding: Finding
    }

    enum Mark {
        case stored
        case pending
        case repair
    }

    struct Span {
        let start: Double
        let end: Double
        let firstSeen: Date
        let lastSeen: Date
    }

    struct CodeSpan {
        let mark: Mark
        let span: Span
    }

    struct RepairMark {
        let at: Double
        let done: LoggedService.Done
    }

    enum LaneEnd {
        case onNow
        case fixed(LoggedService.Done)
        case lastSeen(Date)
    }

    struct Lane: Identifiable {
        let code: String
        let meaning: String
        var listed = true
        let spans: [CodeSpan]
        let repairs: [RepairMark]
        let end: LaneEnd

        var id: String { code }
    }

    struct Tick {
        let at: Double
        let day: DateComponents
    }

    struct Ticks {
        let all: [Tick]
        let areDays: Bool
    }

    enum Verdict {
        case stayedAway([String])
        case cameBack([String], Date)
        case cameBackLater([String], Date)
        case driverSaysWorked
        case driverSaysFailed
        case tooSoon(scansCheckIt: Bool)
    }

    struct Repair {
        let done: LoggedService.Done
        let work: LoggedService.Work?
        let verdict: Verdict
    }

    struct EarlierCode: Identifiable {
        let code: String
        let meaning: String
        var listed = true
        let lastSeen: Date

        var id: String { code }
    }

    let window: Window
    let headline: Headline
    let note: Note
    let engineLight: [Span]
    let engineLightOnNow: Bool
    let lanes: [Lane]
    let lanesOnCar: Int
    let marks: [Mark]
    let scans: [Double]
    let ticks: Ticks
    let repairs: [Repair]
    let earlier: [EarlierCode]
    let fillsABlock: Bool

    var carLanes: ArraySlice<Lane> { lanes.prefix(lanesOnCar) }

    var lanesLeftOut: Int { lanes.count - lanesOnCar }
}

extension HealthHistoryShown {
    init(view: HealthTimelineView) {
        window = Window(from: Date(timeIntervalSince1970: view.windowFromSeconds), savedSince: HealthHistoryShown.date(view.savedSinceSeconds))
        headline = HealthHistoryShown.headline(view.headline)
        note = Note(at: Date(timeIntervalSince1970: view.note.atSeconds), finding: HealthHistoryShown.finding(view.note))
        engineLight = view.engineLight.map(Span.init(view:))
        engineLightOnNow = view.engineLightOnNow
        lanes = view.lanes.map(Lane.init(view:))
        lanesOnCar = Int(view.lanesOnCar)
        marks = view.marks.map(HealthHistoryShown.mark)
        scans = view.scans.map(\.doubleValue)
        ticks = Ticks(
            all: view.ticks.map { Tick(at: $0.at, day: DateComponents(year: Int($0.year), month: Int($0.month), day: Int($0.dayOfMonth))) },
            areDays: view.ticksAreDays
        )
        repairs = view.repairs.map { Repair(done: LoggedService.done($0.done), work: $0.work.map(LoggedService.work), verdict: HealthHistoryShown.verdict($0.verdict)) }
        earlier = view.earlier.map { EarlierCode(code: $0.code, meaning: CarCodes.meaning($0.meaning), listed: CarCodes.listed($0.meaning), lastSeen: Date(timeIntervalSince1970: $0.lastSeenSeconds)) }
        fillsABlock = view.fillsABlock
    }

    private static func date(_ seconds: KotlinDouble?) -> Date? {
        seconds.map { Date(timeIntervalSince1970: $0.doubleValue) }
    }

    private static func headline(_ headline: HealthHeadlineView) -> Headline {
        if let none = headline as? NoCodesHeadlineView {
            return .noCodes(since: Date(timeIntervalSince1970: none.sinceSeconds))
        }
        if let on = headline as? CodesOnHeadlineView {
            return .codesOn(count: Int(on.count), since: date(on.sinceSeconds))
        }
        if headline is EngineLightHeadlineView {
            return .engineLight
        }
        guard headline is IncompleteHeadlineView else {
            preconditionFailure("no case for \(headline)")
        }
        return .incomplete
    }

    private static func finding(_ note: HealthNoteView) -> Note.Finding {
        if note is AllClearNoteView {
            return .allClear
        }
        if let checking = note as? StillCheckingNoteView {
            return .stillChecking(ready: Int(checking.ready), supported: Int(checking.supported))
        }
        if note is NoMonitorsNoteView {
            return .noMonitors
        }
        if note is CodesFoundNoteView {
            return .codesFound
        }
        if note is EngineLightNoteView {
            return .engineLight
        }
        if note is NotAllReadNoteView {
            return .notAllRead
        }
        guard let cleared = note as? ClearedNoteView else {
            preconditionFailure("no case for \(note)")
        }
        return .cleared(confirmed: cleared.confirmed)
    }

    fileprivate static func mark(_ mark: LaneMarkView) -> Mark {
        if mark == LaneMarkView.stored {
            return .stored
        }
        if mark == LaneMarkView.pending {
            return .pending
        }
        guard mark == LaneMarkView.repair else {
            preconditionFailure("no case for \(mark)")
        }
        return .repair
    }

    private static func verdict(_ verdict: FixVerdictView) -> Verdict {
        if let stayed = verdict as? StayedAwayView {
            return .stayedAway(stayed.codes)
        }
        if let back = verdict as? CameBackView {
            return .cameBack(back.codes, Date(timeIntervalSince1970: back.atSeconds))
        }
        if let later = verdict as? CameBackLaterView {
            return .cameBackLater(later.codes, Date(timeIntervalSince1970: later.atSeconds))
        }
        if verdict is DriverSaysWorkedView {
            return .driverSaysWorked
        }
        if verdict is DriverSaysFailedView {
            return .driverSaysFailed
        }
        guard let soon = verdict as? TooSoonView else {
            preconditionFailure("no case for \(verdict)")
        }
        return .tooSoon(scansCheckIt: soon.scansCheckIt)
    }
}

extension HealthHistoryShown.Span {
    init(view: HealthSpanView) {
        self.init(start: view.start, end: view.end, firstSeen: Date(timeIntervalSince1970: view.firstSeenSeconds), lastSeen: Date(timeIntervalSince1970: view.lastSeenSeconds))
    }
}

extension HealthHistoryShown.Lane {
    init(view: CodeLaneView) {
        self.init(
            code: view.code,
            meaning: CarCodes.meaning(view.meaning),
            listed: CarCodes.listed(view.meaning),
            spans: view.spans.map { HealthHistoryShown.CodeSpan(mark: HealthHistoryShown.mark($0.mark), span: HealthHistoryShown.Span(view: $0.span)) },
            repairs: view.repairs.map { HealthHistoryShown.RepairMark(at: $0.at, done: LoggedService.done($0.done)) },
            end: HealthHistoryShown.Lane.end(view.end)
        )
    }

    private static func end(_ end: LaneEndView) -> HealthHistoryShown.LaneEnd {
        if end is OnNowEndView {
            return .onNow
        }
        if let fixed = end as? FixedEndView {
            return .fixed(LoggedService.done(fixed.done))
        }
        guard let seen = end as? LastSeenEndView else {
            preconditionFailure("no case for \(end)")
        }
        return .lastSeen(Date(timeIntervalSince1970: seen.atSeconds))
    }
}
