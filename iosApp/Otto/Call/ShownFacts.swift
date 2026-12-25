import OttoShared

struct ShownUpcoming: Equatable {
    let item: String
    let due: DueService?
}

struct ShownFacts: Equatable {
    enum Topic: String {
        case car = "Car"
        case carFound = "CarFound"
        case openProblem = "OpenProblem"
        case codesCleared = "CodesCleared"
        case causes = "Causes"
        case repairGuide = "RepairGuide"
        case fluidLeak = "FluidLeak"
        case recalls = "Recalls"
        case monitorTests = "MonitorTests"
        case obdPort = "ObdPort"
        case pastDrives = "PastDrives"

        var label: String {
            switch self {
            case .car: Words.cardCarLabel
            case .carFound: Words.cardCarFoundLabel
            case .openProblem: Words.cardProblemLabel
            case .codesCleared: Words.cardClearedLabel
            case .causes: Words.cardCausesLabel
            case .repairGuide: Words.cardGuideLabel
            case .fluidLeak: Words.cardFluidLabel
            case .recalls: Words.cardRecallsLabel
            case .monitorTests: Words.cardMonitorsLabel
            case .obdPort: Words.cardPortLabel
            case .pastDrives: Words.cardDrivesLabel
            }
        }

        var source: String {
            switch self {
            case .car: Words.cardFromYourGarage
            case .carFound, .codesCleared, .monitorTests: Words.cardFromTheCar
            case .openProblem: Words.cardFromPastCalls
            case .causes, .repairGuide, .fluidLeak, .obdPort: Words.cardFromGuides
            case .recalls: Words.cardFromNhtsa
            case .pastDrives: Words.cardFromYourDrives
            }
        }

        var icon: OttoIcon {
            switch self {
            case .car, .carFound: .car
            case .openProblem, .pastDrives: .history
            case .codesCleared, .repairGuide, .monitorTests: .check
            case .causes, .fluidLeak, .recalls: .engine
            case .obdPort: .link
            }
        }
    }

    enum Line: Equatable {
        case fact(String, String)
        case point(Int?, String, detail: String?)
    }

    let topic: Topic
    let title: String
    let lines: [Line]
    let note: String?
}

extension ShownFacts {
    init(view: FactsCardView) {
        guard let topic = Topic(rawValue: view.topic) else {
            preconditionFailure("no case for the card topic \(view.topic)")
        }
        self.init(topic: topic, title: view.title, lines: view.lines.map(ShownFacts.line), note: view.note)
    }

    private static func line(_ line: CardLineView) -> Line {
        if let fact = line as? FactLineView {
            return .fact(fact.name, fact.value)
        }
        guard let point = line as? PointLineView else {
            preconditionFailure("no case for \(line)")
        }
        return .point(point.number.map { Int($0.intValue) }, point.title, detail: point.detail)
    }
}
