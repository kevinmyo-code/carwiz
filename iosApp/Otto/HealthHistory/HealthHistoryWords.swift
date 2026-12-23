import Foundation

enum HealthHistoryWords {
    static func windowLine(_ car: String, _ window: HealthHistoryShown.Window) -> String {
        guard let since = window.savedSince else { return Words.healthLastMonths(car) }
        return Words.healthSince(car, day(since, in: window))
    }

    static func headline(_ shown: HealthHistoryShown) -> String {
        switch shown.headline {
        case let .noCodes(since):
            return Words.healthNoCodesSince(unbroken(since, in: shown.window))
        case let .codesOn(count, since?):
            return Words.healthCodesSince(count, unbroken(since, in: shown.window))
        case let .codesOn(count, nil):
            return Words.healthCodes(count)
        case .engineLight:
            return Words.healthEngineLight
        case .incomplete:
            return Words.healthWordIncomplete
        }
    }

    static func note(_ shown: HealthHistoryShown) -> String {
        let at = day(shown.note.at, in: shown.window)
        switch shown.note.finding {
        case .allClear:
            return Words.healthNoteClear(at)
        case let .stillChecking(ready, supported):
            return Words.healthNoteStillChecking(at, ready, supported)
        case .noMonitors:
            return Words.healthNoteNoMonitors(at)
        case .codesFound:
            return Words.healthNoteCodes(at)
        case .engineLight:
            return Words.healthNoteLight(at)
        case .notAllRead:
            return Words.healthNoteNotRead(at)
        case let .cleared(confirmed):
            return confirmed ? Words.healthNoteCleared(at) : Words.healthNoteNotCleared(at)
        }
    }

    static func end(_ end: HealthHistoryShown.LaneEnd, in window: HealthHistoryShown.Window) -> String {
        switch end {
        case .onNow:
            return Words.healthOnNow
        case let .fixed(done):
            return Words.healthFixed(doneInASentence(done))
        case let .lastSeen(at):
            return Words.healthLastSeen(day(at, in: window))
        }
    }

    static func verdict(_ verdict: HealthHistoryShown.Verdict, in window: HealthHistoryShown.Window) -> String {
        switch verdict {
        case let .stayedAway(codes):
            return Words.healthStayedAway(listed(codes))
        case let .cameBack(codes, at):
            return Words.healthCameBack(listed(codes), day(at, in: window))
        case let .cameBackLater(codes, at):
            return Words.healthCameBackLater(listed(codes), day(at, in: window))
        case .driverSaysWorked:
            return Words.healthYouSaidWorked
        case .driverSaysFailed:
            return Words.healthYouSaidFailed
        case let .tooSoon(scansCheckIt):
            return scansCheckIt ? Words.healthTooSoonScans : Words.healthTooSoon
        }
    }

    static func repair(_ work: LoggedService.Work?) -> String {
        work.map(CarLogWords.work) ?? Words.healthRepair
    }

    static func shortDone(_ done: LoggedService.Done) -> String {
        switch done {
        case .on:
            return DriveWords.monthAndDay(done.day)
        case let .about(roughly):
            return Words.maintenanceAbout(month(roughly))
        }
    }

    static func mark(_ mark: HealthHistoryShown.Mark) -> String {
        switch mark {
        case .stored:
            return Words.codeKindStored
        case .pending:
            return Words.codeKindPending
        case .repair:
            return Words.healthRepair
        }
    }

    static func tick(_ tick: HealthHistoryShown.Tick, areDays: Bool) -> String {
        areDays ? DriveWords.monthAndDay(tick.day) : month(DriveWords.date(tick.day))
    }

    static func spoken(_ lane: HealthHistoryShown.Lane, in window: HealthHistoryShown.Window) -> String {
        let spans = lane.spans.map { spoken(mark($0.mark), $0.span, in: window) }
        let repairs = lane.repairs.map { Words.healthSpokenDay(Words.healthRepair, doneInASentence($0.done)) }
        return sentences(["\(lane.code), \(lane.meaning)"] + spans + repairs + [end(lane.end, in: window)])
    }

    static func spoken(light spans: [HealthHistoryShown.Span], in window: HealthHistoryShown.Window) -> String {
        sentences([Words.healthLight] + spans.map { spoken(Words.healthSpokenOn, $0, in: window) })
    }

    static func spoken(_ kind: String, _ span: HealthHistoryShown.Span, in window: HealthHistoryShown.Window) -> String {
        let first = day(span.firstSeen, in: window)
        let last = day(span.lastSeen, in: window)
        return first == last ? Words.healthSpokenDay(kind, first) : Words.healthSpokenDays(kind, first, last)
    }

    private static func sentences(_ parts: [String]) -> String {
        parts.joined(separator: ". ")
    }

    private static func listed(_ codes: [String]) -> String {
        codes.joined(separator: ", ")
    }

    private static func doneInASentence(_ done: LoggedService.Done) -> String {
        switch done {
        case .on:
            return DriveWords.monthAndDay(done.day)
        case let .about(roughly):
            return Words.healthAbout(month(roughly))
        }
    }

    private static func month(_ at: Date) -> String {
        at.formatted(.dateTime.month(.abbreviated))
    }

    static func day(_ at: Date, in window: HealthHistoryShown.Window) -> String {
        at < window.from ? CarLogWords.day(at) : DriveWords.monthAndDay(at)
    }

    private static func unbroken(_ at: Date, in window: HealthHistoryShown.Window) -> String {
        day(at, in: window).replacingOccurrences(of: " ", with: "\u{00A0}")
    }
}
