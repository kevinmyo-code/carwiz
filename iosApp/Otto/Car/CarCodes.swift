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
        let meaning: String?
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
}

extension CarCodes {
    init(view: CodesView) {
        rows = view.rows.map { Row(code: $0.code, kinds: $0.kinds.map(CarCodes.kind), meaning: $0.meaning, frame: CodeFrame(view: $0.frame)) }
        noCodes = view.noCodes
        failures = view.failures.map { Failure(kind: CarCodes.kind($0.kind), noAnswer: $0.noAnswer) }
    }

    private static func kind(_ name: String) -> Kind {
        guard let kind = kinds[name] else {
            preconditionFailure("no code kind named \(name)")
        }
        return kind
    }

    private static let kinds: [String: Kind] = ["Stored": .stored, "Pending": .pending, "Permanent": .permanent]
}
