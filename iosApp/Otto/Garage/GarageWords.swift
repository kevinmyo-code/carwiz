import Foundation
import OttoShared

struct ProblemText {
    let what: String
    let tip: String
}

enum GarageWords {
    static let title = "My garage"
    static let anotherCar = "Another car"
    static let anotherCarLine = "Not in your garage. Otto saves nothing about it."
    static let adapterTitle = "OBD adapter"
    static let adapterThisPhone = "This phone uses"
    static let adapterNone = "No adapter yet. Plug one into the port under the dash, then find it."
    static let adapterFindTitle = "Find an adapter"
    static let adapterFind = "Find adapters"
    static let adapterUse = "Use"
    static let adapterInUse = "In use"
    static let adapterForget = "Forget"
    static let adapterChange = "Change adapter"

    static func lamp(_ lamp: GarageShown.Lamp) -> String {
        switch lamp {
        case .noAdapter:
            return "No adapter"
        case .waiting:
            return "Adapter connecting"
        case .connected:
            return "Adapter connected"
        case .stopped:
            return "Adapter not connected"
        }
    }

    static func health(_ health: GarageShown.Health) -> String {
        switch health {
        case .notScanned:
            return "Not scanned yet"
        case .clear:
            return "All clear"
        case .incomplete:
            return "Scan incomplete"
        case let .trouble(_, engineLight, codes):
            return engineLight ? "Engine light on" : activeCodes(codes)
        }
    }

    static func scanLine(_ health: GarageShown.Health) -> String? {
        switch health {
        case .notScanned:
            return nil
        case let .clear(scanned):
            return "No codes. Scanned \(ago(scanned))"
        case .incomplete:
            return "Last scan was incomplete. Scan again"
        case let .trouble(scanned, _, codes):
            return "\(activeCodes(codes)). Scanned \(ago(scanned))"
        }
    }

    static func link(_ link: GarageShown.Link) -> String {
        let name = link.adapter
        switch link.stage {
        case .connecting:
            return "Connecting to \(name)"
        case .connected:
            return "Connected to \(name)"
        case .waiting:
            return "Waiting for \(name). Otto connects when it is in range."
        case .paused:
            return "The link to \(name) is paused. Otto reconnects when you open the app."
        case .asleep:
            return "Otto stopped looking for \(name) to save battery. It looks again when you open the app, call, or scan."
        case .lost:
            return "Not connected to \(name)"
        }
    }

    static func missing(_ keys: [String]) -> String {
        let words = keys.map { gaps[$0] ?? $0 }.joined(separator: ", ")
        return words.prefix(1).uppercased() + words.dropFirst()
    }

    static let listingCheck = "Buying a cheap one? Check the listing says \(AdapterPicks.shared.LISTING_WORDS)."

    static func problem(_ key: String) -> ProblemText {
        guard let text = problems[key] else {
            assertionFailure("no words for the scan problem \(key)")
            return ProblemText(what: key, tip: "")
        }
        return text
    }

    private static func activeCodes(_ codes: Int) -> String {
        codes == 1 ? "1 active code" : "\(codes) active codes"
    }

    private static func ago(_ date: Date) -> String {
        RelativeDateTimeFormatter().localizedString(for: date, relativeTo: Date())
    }

    private static let gaps = [
        "make": "make",
        "model": "model",
        "year": "year",
        "engine": "engine",
        "fuel": "fuel type",
        "odometer": "odometer",
        "stale_odometer": "a new odometer reading",
    ]

    private static let problems = [
        "NotAllowed": ProblemText(what: "Otto needs permission to find Bluetooth devices.", tip: "Allow Bluetooth for Otto in the app settings."),
        "BluetoothOff": ProblemText(what: "Bluetooth is off.", tip: "Turn it on so Otto can reach the adapter."),
        "LocationOff": ProblemText(what: "Location is off.", tip: "Turn it on, then try again."),
        "NoAdapterFound": ProblemText(what: "No adapter found.", tip: "Plug the adapter into the port under the dashboard, turn the ignition on, and try again."),
        "CouldNotConnect": ProblemText(what: "Could not connect to the adapter.", tip: "Unplug it and plug it back in. Close other apps that use it, then try again."),
        "NotAnAdapter": ProblemText(what: "That device is not an OBD adapter.", tip: "Try again and pick another device."),
        "AdapterSilent": ProblemText(what: "The adapter did not answer.", tip: "Unplug it, wait a few seconds, plug it back in, and try again."),
        "NoCar": ProblemText(what: "The adapter could not reach the car.", tip: "Turn the ignition on. The engine can stay off. Then try again."),
        "NewStandard": ProblemText(what: "This car uses the newer OBD standard, OBD on UDS. Otto cannot read it yet.", tip: "This scan says nothing about the car's health."),
        "LinkLost": ProblemText(what: "The connection dropped during the scan.", tip: "Keep the phone near the car and try again."),
        "Paused": ProblemText(what: "The scan paused when the app left the screen.", tip: "Keep the app open and try again."),
    ]
}
