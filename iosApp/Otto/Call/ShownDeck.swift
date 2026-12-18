import OttoShared

enum ShownGauge: Equatable {
    case read(value: String, unit: String, low: String, high: String, lit: Int)
    case notRead
    case ended

    static let segments = 12
}

enum ShownCard: Equatable {
    case code(String, meaning: String, pendingOnly: Bool = false)
    case gauge(String, ShownGauge)
    case serviceHistory([LoggedService])

    var label: String {
        switch self {
        case let .code(code, _, _): "Trouble code \(code)"
        case let .gauge(name, _): "Live \(name)"
        case .serviceHistory: "Service history"
        }
    }

    var icon: OttoIcon {
        switch self {
        case .code: .engine
        case .gauge: .gauge
        case .serviceHistory: .history
        }
    }
}

struct ShownDeck: Equatable {
    let cards: [ShownCard]
    let front: Int
    let shows: Int

    static let empty = ShownDeck(cards: [], front: -1, shows: 0)
}

extension ShownDeck {
    init(view: DeckView) {
        cards = view.cards.map(ShownDeck.card)
        front = Int(view.front)
        shows = Int(view.shows)
    }

    private static func card(_ card: CardView) -> ShownCard {
        if let code = card as? CodeCardView {
            return .code(code.code, meaning: code.meaning, pendingOnly: code.pendingOnly)
        }
        if let history = card as? ServiceHistoryCardView {
            return .serviceHistory(LoggedService.all(history.entries))
        }
        let gauge = card as! GaugeCardView
        return .gauge(gauge.name, reading(gauge.reading))
    }

    private static func reading(_ reading: GaugeView) -> ShownGauge {
        if let read = reading as? GaugeReadView {
            return .read(value: read.value, unit: read.unit, low: read.low, high: read.high, lit: Int(read.lit(ticks: Int32(ShownGauge.segments))))
        }
        return reading is GaugeEndedView ? .ended : .notRead
    }

    static let catalyst = ShownCard.code("P0420", meaning: "Catalyst efficiency below threshold, bank 1")
    static let coolant = ShownCard.gauge("coolant temperature", .read(value: "92", unit: "°C", low: "88", high: "96", lit: 6))
}
