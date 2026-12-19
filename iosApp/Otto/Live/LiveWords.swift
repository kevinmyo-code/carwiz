import Foundation

enum LiveWords {
    static let title = "Live data"
    static let about = "Watch the car's readings as they come in"
    static let starting = "Asking the car what it can read"
    static let noAdapter = "No adapter connected. Connect one to see live data."
    static let carSilent = "The car is not answering. Turn the ignition on."
    static let nothingSupported = "This car shares none of the values Otto reads"
    static let notRead = "Not read"
    static let now = "Now"
    static let low = "Low"
    static let high = "High"
    static let average = "Average"
    static let pause = "Pause"
    static let resume = "Resume"

    static func reading(_ count: Int) -> String {
        count == 1 ? "Reading 1 value from the car, once a second" : "Reading \(count) values from the car, once a second"
    }

    static func windowStart(_ minutes: Int) -> String {
        "\(minutes) min ago"
    }

    static func line(_ status: LiveShown.Status) -> String {
        switch status {
        case let .reading(count): reading(count)
        case .starting: starting
        case .noAdapter: noAdapter
        case .carSilent: carSilent
        case .nothingSupported: nothingSupported
        }
    }
}
