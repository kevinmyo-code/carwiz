import OttoShared

enum ShownGauge: Equatable {
    case read(value: String, unit: String, low: String, high: String, lit: Int)
    case notRead
    case ended

    static let segments = 12
}

struct ShownFrameValue: Equatable {
    let name: String
    let amount: String?
}

struct ShownPage: Equatable {
    let title: String
    let site: String
    let url: String
}

struct ShownPages: Equatable {
    let pages: [ShownPage]
    let linesAbove: Int
}

enum ShownCard: Equatable {
    case code(String, meaning: String, pendingOnly: Bool = false)
    case gauge(String, ShownGauge)
    case logbook([LoggedService], lit: Int)
    case upcoming([ShownUpcoming], lit: Int)
    case facts(ShownFacts)
    case freezeFrame(String, meaning: String?, values: [ShownFrameValue])
    case guidedTest(String, name: String, steps: [ShownStep], result: [String])
    case leakHunt(String, sketch: ShownSketch, caption: String, spots: [ShownSpot], sites: [String])
    case misfire(ShownMisfire)
    case webPages(ShownPages)
    case adapter(String, dollars: Int, note: String, listing: String)
    case report(ShownReport)

    var label: String {
        switch self {
        case let .code(code, _, _): "\(Words.cardCodeLabel) \(code)"
        case let .gauge(name, _): "\(Words.cardLiveLabel) \(name)"
        case .logbook: Words.logbook
        case .upcoming: Words.maintenanceUpcoming
        case let .facts(facts): "\(facts.topic.label) \(facts.title)"
        case let .freezeFrame(code, _, _): "\(Words.cardFrameLabel) \(code)"
        case let .guidedTest(code, _, _, _): "\(Words.cardTestLabel) \(code)"
        case let .misfire(misfire): "\(Words.cardMisfireLabel) \(misfire.code)"
        case let .leakHunt(engine, _, _, _, _): "\(Words.cardLeakLabel) \(engine)"
        case .webPages: Words.cardPagesLabel
        case let .adapter(name, _, _, _): "\(Words.cardAdapterLabel) \(name)"
        case .report: Words.cardReportLabel
        }
    }

    var icon: OttoIcon {
        switch self {
        case .code: .engine
        case .gauge: .gauge
        case .logbook: .history
        case .upcoming: .check
        case let .facts(facts): facts.topic.icon
        case .freezeFrame: .gauge
        case .guidedTest: .check
        case .leakHunt: .engine
        case .misfire: .engine
        case .webPages, .adapter: .link
        case .report: .send
        }
    }
}

struct ShownDeck: Equatable {
    let cards: [ShownCard]
    let front: Int
    let shows: Int

    static let empty = ShownDeck(cards: [], front: -1, shows: 0)

    var openReport: ShownReport? {
        cards.lazy.compactMap { card -> ShownReport? in
            guard case let .report(report) = card, report.open else { return nil }
            return report
        }.first
    }

    var webPages: [ShownPages] {
        cards.compactMap { card -> ShownPages? in
            guard case let .webPages(shown) = card else { return nil }
            return shown
        }
    }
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
            return .logbook(LoggedService.all(history.entries), lit: Int(history.lit))
        }
        if let upcoming = card as? UpcomingCardView {
            return .upcoming(upcoming.services.map { ShownUpcoming(item: $0.item, due: $0.due.map(DueService.init(view:))) }, lit: Int(upcoming.lit))
        }
        if let facts = card as? FactsCardView {
            return .facts(ShownFacts(view: facts))
        }
        if let frame = card as? FreezeFrameCardView {
            return .freezeFrame(frame.code, meaning: frame.meaning, values: frame.values.map { ShownFrameValue(name: $0.name, amount: $0.amount) })
        }
        if let test = card as? GuidedTestCardView {
            return .guidedTest(test.code, name: test.name, steps: test.steps.map(ShownStep.init), result: test.result)
        }
        if let hunt = card as? LeakHuntCardView {
            return .leakHunt(hunt.engine, sketch: ShownSketch(hunt.sketch), caption: hunt.caption, spots: hunt.spots.map(ShownSpot.init), sites: hunt.sites)
        }
        if let misfire = card as? MisfireCardView {
            return .misfire(ShownMisfire(misfire.look))
        }
        if let web = card as? WebPagesCardView {
            return .webPages(ShownPages(pages: web.pages.map { ShownPage(title: $0.title, site: $0.site, url: $0.url) }, linesAbove: Int(web.linesAbove)))
        }
        if let adapter = card as? AdapterCardView {
            return .adapter(adapter.name, dollars: Int(adapter.dollars), note: adapter.note, listing: adapter.listing)
        }
        if let report = card as? ReportCardView {
            return .report(ShownReport(view: report))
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
