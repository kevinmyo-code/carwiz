import OttoShared

struct CarCodes {
    enum Kind: Int {
        case stored
        case pending
        case permanent
    }

    struct Row: Identifiable {
        let code: String
        let kinds: [Kind]
        let meaning: String
        let frame: CodeFrame

        var id: String { code }
    }

    struct Failure: Identifiable {
        let kind: Kind
        let noAnswer: Bool

        var id: Kind { kind }
    }

    let rows: [Row]
    let noCodes: Bool
    let failures: [Failure]
    let bmw: BmwCodes?
}

extension GarageShown.Car {
    var clearable: Bool {
        selected && codes?.rows.contains { $0.kinds.contains(.stored) } == true
    }
}

extension CarCodes {
    init(view: CodesView) {
        rows = view.rows.map { Row(code: $0.code, kinds: $0.kinds.map(CarCodes.kind), meaning: CarCodes.meaning($0.meaning), frame: CodeFrame(view: $0.frame)) }
        noCodes = view.noCodes
        failures = view.failures.map(CarCodes.failure)
        bmw = view.bmw.map(BmwCodes.init(view:))
    }

    static func listed(_ view: CodeMeaningView) -> Bool {
        !(view is MakerSpecificMeaningView || view is UnknownMeaningView)
    }

    static func meaning(_ view: CodeMeaningView) -> String {
        if let known = view as? KnownMeaningView {
            return known.text
        }
        if let listed = view as? MakerListedMeaningView {
            return CodesWords.makerListed(listed.text, family: listed.family)
        }
        if view is MakerSpecificMeaningView {
            return CodesWords.makerSpecificMeaning
        }
        guard view is UnknownMeaningView else {
            preconditionFailure("no case for \(view)")
        }
        return CodesWords.unknownMeaning
    }

    static func failure(_ view: CodesFailureView) -> Failure {
        Failure(kind: kind(view.kind), noAnswer: view.noAnswer)
    }

    static func kind(_ name: String) -> Kind {
        guard let kind = kinds[name] else {
            preconditionFailure("no code kind named \(name)")
        }
        return kind
    }

    private static let kinds: [String: Kind] = ["Stored": .stored, "Pending": .pending, "Permanent": .permanent]
}
