import Foundation

extension HealthHistoryShown {
    static let screenshots: [String: HealthHistoryShown] = [
        "health-history": repaired,
        "health-history-on": troubled,
    ]

    static let troubled = HealthHistoryShown(
        window: Window(from: day(12, 8), savedSince: day(12, 8)),
        headline: .codesOn(count: 2, since: day(12, 8)),
        note: Note(at: day(12, 18), finding: .codesFound),
        engineLight: [span(from: (12, 12), to: (12, 18), in: weeks)],
        engineLightOnNow: true,
        lanes: [
            Lane(
                code: "P0301",
                meaning: "Cylinder 1 Misfire Detected",
                spans: [
                    CodeSpan(mark: .pending, span: span(from: (12, 8), to: (12, 12), in: weeks)),
                    CodeSpan(mark: .stored, span: span(from: (12, 12), to: (12, 18), in: weeks)),
                ],
                repairs: [RepairMark(at: weeks.at(12, 14), done: done(12, 14))],
                end: .onNow
            ),
            Lane(
                code: "P1456",
                meaning: CodesWords.makerSpecificMeaning,
                listed: false,
                spans: [CodeSpan(mark: .pending, span: span(from: (12, 18), to: (12, 18), in: weeks))],
                repairs: [],
                end: .onNow
            ),
        ],
        lanesOnCar: 2,
        marks: [.stored, .pending, .repair],
        scans: [(12, 8), (12, 12), (12, 18)].map { weeks.at($0.0, $0.1) },
        ticks: Ticks(all: [Tick(at: 0, day: parts(12, 8)), Tick(at: 0.5, day: parts(12, 15)), Tick(at: 1, day: parts(12, 22))], areDays: true),
        repairs: [Repair(done: done(12, 14), work: .described("New ignition coil"), verdict: .tooSoon(scansCheckIt: true))],
        earlier: [],
        fillsABlock: true
    )

    private static let repaired = HealthHistoryShown(
        window: Window(from: day(6, 22), savedSince: nil),
        headline: .noCodes(since: day(11, 21)),
        note: Note(at: day(12, 20), finding: .allClear),
        engineLight: [span(from: (7, 14), to: (7, 25), in: months), span(from: (8, 16), to: (9, 5), in: months)],
        engineLightOnNow: false,
        lanes: [
            Lane(
                code: "P0171",
                meaning: "System Too Lean (Bank 1)",
                spans: [
                    CodeSpan(mark: .stored, span: span(from: (7, 14), to: (7, 25), in: months)),
                    CodeSpan(mark: .stored, span: span(from: (8, 16), to: (9, 5), in: months)),
                ],
                repairs: [RepairMark(at: months.at(7, 25), done: done(7, 25)), RepairMark(at: months.at(9, 5), done: done(9, 5))],
                end: .fixed(done(9, 5))
            ),
            Lane(
                code: "P0456",
                meaning: "Evaporative Emission System Leak Detected (very small leak)",
                spans: [CodeSpan(mark: .pending, span: span(from: (11, 10), to: (11, 20), in: months))],
                repairs: [RepairMark(at: months.at(11, 21), done: done(11, 21))],
                end: .fixed(done(11, 21))
            ),
        ],
        lanesOnCar: 2,
        marks: [.stored, .pending, .repair],
        scans: [(7, 2), (7, 14), (7, 20), (7, 26), (8, 16), (8, 25), (9, 6), (10, 20), (11, 10), (11, 20), (11, 21), (12, 8), (12, 20)].map { months.at($0.0, $0.1) },
        ticks: Ticks(all: (7 ... 12).map { Tick(at: months.at($0, 1), day: parts($0, 1)) }, areDays: false),
        repairs: [
            Repair(done: done(11, 21), work: .described("Gas cap replaced"), verdict: .stayedAway(["P0456"])),
            Repair(done: done(9, 5), work: .described("Intake hose replaced"), verdict: .stayedAway(["P0171"])),
            Repair(done: done(7, 25), work: .described("MAF sensor cleaned"), verdict: .cameBack(["P0171"], day(8, 16))),
        ],
        earlier: [EarlierCode(code: "P0420", meaning: "Catalyst System Efficiency Below Threshold (Bank 1)", lastSeen: day(3, 2))],
        fillsABlock: true
    )

    private struct Stretch {
        let from: Date
        let until: Date

        func at(_ month: Int, _ day: Int) -> Double {
            HealthHistoryShown.day(month, day).timeIntervalSince(from) / until.timeIntervalSince(from)
        }
    }

    private static let weeks = Stretch(from: day(12, 8), until: day(12, 22))
    private static let months = Stretch(from: day(6, 22), until: day(12, 22))

    private static func span(from first: (Int, Int), to last: (Int, Int), in stretch: Stretch) -> Span {
        Span(start: stretch.at(first.0, first.1), end: stretch.at(last.0, last.1), firstSeen: day(first.0, first.1), lastSeen: day(last.0, last.1))
    }

    private static func parts(_ month: Int, _ day: Int) -> DateComponents {
        DateComponents(year: 2026, month: month, day: day)
    }

    private static func day(_ month: Int, _ day: Int) -> Date {
        DriveWords.date(parts(month, day))
    }

    private static func done(_ month: Int, _ day: Int) -> LoggedService.Done {
        .on(parts(month, day))
    }
}
