import Foundation

enum PrintedHealth {
    static func sections(_ shown: HealthHistoryShown) -> [PrintedScan.Section] {
        let sections: [PrintedScan.Section?] = [now(shown), repairs(shown), earlier(shown)]
        return sections.compactMap { $0 }
    }

    private static func now(_ shown: HealthHistoryShown) -> PrintedScan.Section {
        var rows: [PrintedScan.Row] = [.line(HealthHistoryWords.headline(shown)), .line(note(shown))]
        if !shown.engineLight.isEmpty {
            rows.append(.line(HealthHistoryWords.spoken(light: shown.engineLight, in: shown.window)))
        }
        rows += shown.lanes.map { lane in
            let spans = lane.spans.map { HealthHistoryWords.spoken(HealthHistoryWords.mark($0.mark), $0.span, in: shown.window) }
            return .code(lane.code, meaning: ([unended(printed(lane.meaning, listed: lane.listed))] + spans).joined(separator: ". "), tag: HealthHistoryWords.end(lane.end, in: shown.window))
        }
        return PrintedScan.Section(head: HealthHistoryWords.windowLine(Words.shareHealthHead, shown.window), rows: rows)
    }

    private static func repairs(_ shown: HealthHistoryShown) -> PrintedScan.Section? {
        guard !shown.repairs.isEmpty else { return nil }
        return PrintedScan.Section(head: Words.healthRepairs, rows: shown.repairs.map { repair in
            .line(Words.shareRepair(HealthHistoryWords.shortDone(repair.done), HealthHistoryWords.repair(repair.work), verdict(repair.verdict, in: shown.window)))
        })
    }

    private static func earlier(_ shown: HealthHistoryShown) -> PrintedScan.Section? {
        guard !shown.earlier.isEmpty else { return nil }
        return PrintedScan.Section(head: Words.healthEarlier, rows: shown.earlier.map { code in
            .code(code.code, meaning: printed(code.meaning, listed: code.listed), tag: Words.healthLastSeen(CarLogWords.day(code.lastSeen)))
        })
    }

    private static func printed(_ meaning: String, listed: Bool) -> String {
        listed ? meaning : Words.shareScanMakerCode
    }

    private static func unended(_ sentence: String) -> String {
        sentence.hasSuffix(".") ? String(sentence.dropLast()) : sentence
    }

    private static func note(_ shown: HealthHistoryShown) -> String {
        let at = HealthHistoryWords.day(shown.note.at, in: shown.window)
        switch shown.note.finding {
        case let .stillChecking(ready, supported):
            return Words.shareHealthChecking(at, ready, supported)
        case .notAllRead:
            return Words.shareHealthNotRead(at)
        case let .cleared(confirmed):
            return confirmed ? Words.shareHealthCleared(at) : Words.shareHealthNotCleared(at)
        case .allClear, .noMonitors, .codesFound, .engineLight:
            return HealthHistoryWords.note(shown)
        }
    }

    private static func verdict(_ verdict: HealthHistoryShown.Verdict, in window: HealthHistoryShown.Window) -> String {
        switch verdict {
        case .driverSaysWorked:
            return Words.shareOwnerSaidWorked
        case .driverSaysFailed:
            return Words.shareOwnerSaidFailed
        case .tooSoon:
            return Words.healthTooSoon
        case .stayedAway, .cameBack, .cameBackLater:
            return HealthHistoryWords.verdict(verdict, in: window)
        }
    }
}
