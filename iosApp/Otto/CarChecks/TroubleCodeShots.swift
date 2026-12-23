import OttoShared
import SwiftUI

enum TroubleCodeShots {
    static func named(_ name: String) -> AnyView? {
        switch name {
        case "trouble-code": AnyView(screen(misfire, misfireFacts))
        case "freezeframe": AnyView(screen(misfire, .loading))
        case "freezeframetrend": AnyView(screen(shortMisfire, .loading, trend: leanTrend))
        case "freezeframenone": AnyView(screen(makerCode, .known(playbook: nil, bulletins: [], ownerReports: [])))
        default: nil
        }
    }

    private static func screen(_ code: CarCodes.Row, _ facts: CodeFacts, trend: CodeFrame.Trend? = nil) -> TroubleCodeScreen {
        TroubleCodeScreen(code: code, facts: facts, trend: trend, onDeeperLook: {}, onBack: {})
    }

    private static let rows = GarageShot.cars[0].codes?.rows ?? []
    private static let misfire = rows[0]
    private static let makerCode = rows[1]

    private static let shortMisfire: CarCodes.Row = {
        guard case let .saved(sheet) = misfire.frame else { return misfire }
        return CarCodes.Row(code: misfire.code, kinds: [.stored], meaning: misfire.meaning, frame: .saved(CodeFrame.Sheet(read: sheet.read, condition: sheet.condition, rows: Array(sheet.rows.prefix(3)))))
    }()

    private static let guidedTest: CodeFacts.SelfTest? = {
        guard case let .guidedTest(_, name, steps, _)? = ShownDeck(view: SampleDecks.shared.guidedTest).cards.first else { return nil }
        return CodeFacts.SelfTest(name: name, steps: steps, outcome: .stepsLeft(1))
    }()

    private static let misfireMap: ShownMisfire? = {
        guard case let .misfire(misfire)? = ShownDeck(view: SampleDecks.shared.misfire).cards.first else { return nil }
        return misfire
    }()

    private static let misfireFacts = CodeFacts.known(
        playbook: CodeFacts.Playbook(
            causes: ["Worn spark plug", "Failed ignition coil", "Vacuum leak near the cylinder"],
            fix: "Swap the coil with a neighbor. If the misfire follows it, replace the coil.",
            costLow: 60,
            costHigh: 400,
            alsoCovers: ["P0302", "P0303"],
            test: guidedTest,
            misfire: misfireMap
        ),
        bulletins: [CodeFacts.Finding(text: "Coil connectors can corrode on this engine", source: "Bulletin 12-034")],
        ownerReports: []
    )

    private static let leanTrend = CodeFrame.Trend(
        name: "Long trim, bank 1",
        from: DateComponents(year: 2026, month: 11, day: 29),
        line: [0.30, 0.34, nil, 0.31, 0.36, 0.28, nil, 0.24, 0.27, 0.74, 0.70, 0.76, nil, 0.72, 0.30, 0.26, 0.22, nil, 0.25, 0.29, 0.31].enumerated().compactMap { day, y in
            y.map { CGPoint(x: Double(day) / 20, y: $0) }
        },
        codeSet: 10.0 / 20
    )
}
