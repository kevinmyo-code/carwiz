import Foundation
import OttoShared

struct LiveShown {
    enum Status {
        case starting
        case noAdapter
        case carSilent
        case nothingSupported
        case reading(Int, from: ReadCar)
    }

    enum ReadCar {
        case pickedCar
        case anotherCar(name: String?)
    }

    struct Stats {
        let low: String
        let high: String
        let average: String
    }

    struct TracePoint: Equatable {
        let x: Double
        let y: Double?
    }

    struct Value: Identifiable {
        let id: String
        let name: String
        let unit: String
        let newest: String?
        let stats: Stats?
        let trace: [TracePoint]
    }

    let status: Status
    let focus: Value?
    let others: [Value]
    let windowMinutes: Int

    static let starting = LiveShown(status: .starting, focus: nil, others: [], windowMinutes: 0)
}

extension LiveShown {
    init(board: LiveBoardView, focus key: String?) {
        status = LiveShown.status(board.status)
        focus = board.focus(key: key).map(LiveShown.value)
        others = board.others(key: key).map(LiveShown.value)
        windowMinutes = Int(board.windowMinutes)
    }

    private static func value(_ view: LiveValueView) -> Value {
        Value(
            id: view.key,
            name: view.name,
            unit: view.unit,
            newest: view.newest,
            stats: view.stats.map { Stats(low: $0.low, high: $0.high, average: $0.average) },
            trace: view.trace.map { TracePoint(x: $0.x, y: $0.y?.doubleValue) }
        )
    }

    private static func status(_ view: LiveStatusView) -> Status {
        if let reading = view as? LiveReadingView {
            return .reading(Int(reading.values), from: reading.isAnotherCar ? .anotherCar(name: reading.anotherCarName) : .pickedCar)
        }
        if view is LiveNoAdapterView {
            return .noAdapter
        }
        if view is LiveCarSilentView {
            return .carSilent
        }
        if view is LiveNothingSupportedView {
            return .nothingSupported
        }
        return .starting
    }
}
