import OttoShared

enum CodesStart {
    case scan
    case askToClear
}

enum CodesStep {
    struct Stored: Identifiable {
        let code: String
        let meaning: String

        var id: String { code }
    }

    struct Told {
        let title: String
        let body: String
        var needsAdapter = false
    }

    case idle
    case scanning
    case checking
    case clearing
    case asking([Stored])
    case told(Told)

    var free: Bool {
        switch self {
        case .idle, .told: true
        case .scanning, .checking, .clearing, .asking: false
        }
    }

    var busy: Bool {
        switch self {
        case .scanning, .checking, .clearing: true
        case .idle, .told, .asking: false
        }
    }
}

extension CodesStep {
    init(view: CodesStepView) {
        switch view {
        case is CodesIdleView:
            self = .idle
        case is CodesScanningView:
            self = .scanning
        case is CodesCheckingView:
            self = .checking
        case is CodesClearingView:
            self = .clearing
        case let asking as CodesAskingView:
            self = .asking(asking.stored.map { Stored(code: $0.code, meaning: CarCodes.meaning($0.meaning)) })
        case let failed as CodesScanFailedView:
            self = .told(Told(title: Words.scanFailedTitle, body: CodesStep.named(CodesStep.misses, failed.why), needsAdapter: failed.why == CodesStep.noAdapter))
        case let refused as CodesRefusedView:
            self = .told(Told(title: Words.notClearedTitle, body: CodesStep.named(CodesStep.refusals, refused.why), needsAdapter: refused.why == CodesStep.noAdapter))
        case let ended as CodesEndedView:
            self = .told(CodesStep.named(CodesStep.ends, ended.end))
        default:
            preconditionFailure("no case for \(view)")
        }
    }

    private static func named<Value>(_ table: [String: Value], _ name: String) -> Value {
        guard let value = table[name] else {
            preconditionFailure("no words for \(name)")
        }
        return value
    }

    private static let noAdapter = "NoAdapter"

    private static let misses: [String: String] = [
        noAdapter: Words.scanMissedNoAdapter,
        "NoAnswer": Words.scanMissedNoAnswer,
        "CodesNotRead": Words.scanMissedCodesNotRead,
        "AnotherCar": Words.scanMissedAnotherCar,
        "VinNotRead": Words.scanMissedVinNotRead,
    ]

    private static let refusals: [String: String] = [
        noAdapter: Words.clearRefusedNoAdapter,
        "NoCar": Words.clearRefusedNoCar,
        "AnotherCar": Words.clearRefusedAnotherCar,
        "CarUnknown": Words.clearRefusedCarUnknown,
        "NotAnswering": Words.clearRefusedNotAnswering,
        "NothingStored": Words.clearRefusedNothingStored,
        "Moving": Words.clearRefusedMoving,
        "SpeedUnknown": Words.clearRefusedSpeedUnknown,
        "CarRefused": Words.clearRefusedCarRefused,
    ]

    private static let ends: [String: Told] = [
        "Cleared": Told(title: Words.codesClearedTitle, body: Words.codesCleared),
        "CameBack": Told(title: Words.codesCameBackTitle, body: Words.codesCameBack),
        "Unconfirmed": Told(title: Words.codesUnconfirmedTitle, body: Words.codesUnconfirmed),
    ]
}
