import Foundation

enum LiveWords {
    static let title = Words.liveData
    static let about = Words.liveDataAbout
    static let starting = Words.liveStarting
    static let noAdapter = Words.liveNoAdapter
    static let carSilent = Words.liveCarSilent
    static let nothingSupported = Words.liveNothingSupported
    static let notRead = Words.liveNotRead
    static let now = Words.liveWindowEnd
    static let low = Words.liveLow
    static let high = Words.liveHigh
    static let average = Words.liveAverage
    static let pause = Words.livePause
    static let resume = Words.liveResume

    static func reading(_ count: Int) -> String {
        Words.liveReading(count)
    }

    static func windowStart(_ minutes: Int) -> String {
        Words.liveWindowStart(minutes)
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
