import Foundation
import OttoShared

struct ProblemText {
    let what: String
    let tip: String
}

enum GarageWords {
    static let title = Words.garageTitle
    static let anotherCar = Words.anotherCar
    static let anotherCarLine = Words.anotherCarLine
    static let adapterTitle = Words.adapterTitle
    static let adapterThisPhone = Words.adapterThisPhone
    static let adapterNone = Words.adapterNone
    static let adapterFindTitle = Words.adapterFindTitle
    static let adapterFind = Words.adapterFind
    static let adapterUse = Words.adapterUse
    static let adapterInUse = Words.adapterInUse
    static let adapterForget = Words.forget
    static let adapterChange = Words.adapterChange
    static let notificationsOffLine = "Otto cannot show car alerts."
    static let bluetoothHowToAllow = "Allow Bluetooth for Otto in the app settings."
    static let debugLogNotShared = "Could not share the debug log. Try again."

    static func lamp(_ lamp: GarageShown.Lamp) -> String {
        switch lamp {
        case .noAdapter:
            return Words.adapterLampNone
        case .waiting:
            return Words.adapterLampWaiting
        case .connected:
            return Words.adapterLampConnected
        case .stopped:
            return Words.adapterLampStopped
        }
    }

    static func health(_ health: GarageShown.Health) -> String {
        switch health {
        case .notScanned:
            return Words.healthNotScanned
        case .clear:
            return Words.healthWordClear
        case .stillChecking:
            return Words.healthWordStillChecking
        case .incomplete:
            return Words.healthWordIncomplete
        case let .trouble(_, engineLight, codes):
            return engineLight ? Words.healthEngineLight : activeCodes(codes)
        }
    }

    static func scanLine(_ health: GarageShown.Health) -> String? {
        switch health {
        case .notScanned:
            return nil
        case let .clear(scanned):
            return Words.homeClearScanned(ago(scanned))
        case let .stillChecking(scanned, ready, supported):
            return Words.healthStillChecking(ago(scanned), ready, supported)
        case .incomplete:
            return Words.healthIncomplete
        case let .trouble(scanned, _, codes):
            return "\(activeCodes(codes)). Scanned \(ago(scanned))"
        }
    }

    static func link(_ link: GarageShown.Link) -> String {
        let name = link.adapter
        switch link.stage {
        case .connecting:
            return Words.linkConnecting(name)
        case .connected:
            return Words.linkConnected(name)
        case .waiting:
            return Words.linkReconnecting(name)
        case .paused:
            return Words.linkPaused(name)
        case .asleep:
            return Words.linkAsleep(name)
        case .lost:
            return Words.linkLost(name)
        }
    }

    static func missing(_ keys: [String]) -> String {
        let words = gapWords(keys).joined(separator: ", ")
        return words.prefix(1).uppercased() + words.dropFirst()
    }

    static func needed(_ keys: [String]) -> String {
        Words.recallsNeedDetails(listed(gapWords(keys)))
    }

    static func listed(_ names: [String]) -> String {
        guard names.count > 1, let last = names.last else { return names.joined() }
        return Words.listAnd(names.dropLast().joined(separator: ", "), last)
    }

    private static func gapWords(_ keys: [String]) -> [String] {
        keys.map { gaps[$0] ?? $0 }
    }

    static let listingCheck = Words.problemNoAdapterListing(AdapterPicks.shared.LISTING_WORDS)

    static func problem(_ key: String) -> ProblemText {
        guard let text = problems[key] else {
            assertionFailure("no words for the scan problem \(key)")
            return ProblemText(what: key, tip: "")
        }
        return text
    }

    private static func activeCodes(_ codes: Int) -> String {
        Words.healthCodes(codes)
    }

    static func ago(_ date: Date) -> String {
        let now = Date()
        if now.timeIntervalSince(date) < 60 {
            return Words.justNow
        }
        return RelativeDateTimeFormatter().localizedString(for: date, relativeTo: now)
    }

    private static let gaps = [
        "make": Words.gapMake,
        "model": Words.gapModel,
        "year": Words.gapYear,
        "engine": Words.gapEngine,
        "fuel": Words.gapFuel,
        "odometer": Words.gapOdometer,
        "stale_odometer": Words.gapStaleOdometer,
    ]

    private static let problems = [
        "NotAllowed": ProblemText(what: Words.problemNotAllowed, tip: bluetoothHowToAllow),
        "BluetoothOff": ProblemText(what: Words.problemBluetoothOff, tip: Words.problemBluetoothOffTip),
        "LocationOff": ProblemText(what: Words.problemLocationOff, tip: "Turn it on, then try again."),
        "NoAdapterFound": ProblemText(what: Words.problemNoAdapter, tip: Words.problemNoAdapterTip),
        "CouldNotConnect": ProblemText(what: Words.problemCouldNotConnect, tip: Words.problemCouldNotConnectTip),
        "NotAnAdapter": ProblemText(what: Words.problemNotAnAdapter, tip: Words.problemNotAnAdapterTip),
        "AdapterSilent": ProblemText(what: Words.problemAdapterSilent, tip: Words.problemAdapterSilentTip),
        "NoCar": ProblemText(what: Words.problemNoCar, tip: Words.problemNoCarTip),
        "NewStandard": ProblemText(what: Words.problemNewStandard, tip: Words.problemNewStandardTip),
        "LinkLost": ProblemText(what: Words.problemLinkLost, tip: Words.problemLinkLostTip),
        "Paused": ProblemText(what: Words.problemLinkPaused, tip: Words.problemLinkPausedTip),
    ]
}
