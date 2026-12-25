import Foundation

enum LiveWords {
    static let title = Words.liveData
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

    static func reading(_ count: Int, from car: LiveShown.ReadCar) -> String {
        switch car {
        case .pickedCar: Words.liveReading(count)
        case let .anotherCar(name?): Words.liveReadingNamedCar(count, name)
        case .anotherCar(nil): Words.liveReadingAnotherCar(count)
        }
    }

    static func windowStart(_ minutes: Int) -> String {
        Words.liveWindowStart(minutes)
    }

    static func line(_ status: LiveShown.Status, paused: Bool) -> String {
        switch status {
        case .reading where paused: Words.livePaused
        case let .reading(count, car): reading(count, from: car)
        case .starting: starting
        case .noAdapter: noAdapter
        case .carSilent: carSilent
        case .nothingSupported: nothingSupported
        }
    }
}
