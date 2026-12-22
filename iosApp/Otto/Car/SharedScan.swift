import Foundation
import OttoShared

struct SharedScan {
    struct Shows {
        var vin = false
        var guess = false
    }

    struct Odometer {
        enum Source: String {
            case car = "Car"
            case told = "Told"
            case estimated = "Estimated"
        }

        let distance: Int
        let source: Source
        let read: Date
    }

    struct Code {
        let code: String
        let kinds: [CarCodes.Kind]
        let meaning: String
    }

    enum Frame {
        case stored(code: String, CodeFrame.Sheet)
        case noneStored
        case notRead
    }

    struct Readiness {
        let lightOn: Bool
        let monitors: [LastScan.MonitorRow]
    }

    struct Guess {
        let codes: [String]
        let repairs: [String]
        let call: Date
    }

    let scanned: Date
    let vin: String?
    let odometer: Odometer?
    let codes: [Code]
    let noCodes: Bool
    let codesNotRead: [CarCodes.Failure]
    let bmw: BmwCodes?
    let frame: Frame
    let readiness: Readiness?
    let lastClear: Date?
    let guesses: [Guess]
}

extension SharedScan {
    init(view: SharedScanView) {
        scanned = Date(timeIntervalSince1970: view.scannedSeconds)
        vin = view.vin
        odometer = view.odometer.map(SharedScan.odometer)
        codes = view.codes.map { Code(code: $0.code, kinds: $0.kinds.map(CarCodes.kind), meaning: SharedScan.meaning($0.meaning)) }
        noCodes = view.noCodes
        codesNotRead = view.codesNotRead.map(CarCodes.failure)
        bmw = view.bmw.map(BmwCodes.init(view:))
        frame = SharedScan.frame(view.frame)
        readiness = view.readiness.map { readiness in
            Readiness(lightOn: readiness.lightOn, monitors: readiness.monitors.map { LastScan.MonitorRow(monitor: $0.monitor, ready: $0.ready) })
        }
        lastClear = view.lastClearSeconds.map { Date(timeIntervalSince1970: $0.doubleValue) }
        guesses = view.guesses.map { Guess(codes: $0.codes, repairs: $0.repairs, call: Date(timeIntervalSince1970: $0.callSeconds)) }
    }

    private static func odometer(_ view: SharedOdometerView) -> Odometer {
        guard let source = Odometer.Source(rawValue: view.source) else {
            preconditionFailure("no odometer source named \(view.source)")
        }
        return Odometer(distance: Int(view.distance), source: source, read: Date(timeIntervalSince1970: view.readSeconds))
    }

    private static func meaning(_ view: CodeMeaningView) -> String {
        view is MakerSpecificMeaningView || view is UnknownMeaningView ? Words.shareScanMakerCode : CarCodes.meaning(view)
    }

    private static func frame(_ view: SharedFrameView) -> Frame {
        if let stored = view as? SharedFrameStoredView {
            return .stored(code: stored.code, CodeFrame.sheet(stored.sheet))
        }
        if view is SharedFrameNoneStoredView {
            return .noneStored
        }
        guard view is SharedFrameNotReadView else {
            preconditionFailure("no case for \(view)")
        }
        return .notRead
    }
}
