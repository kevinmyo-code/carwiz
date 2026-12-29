import SwiftUI

struct CallCardView: View {
    let card: ShownCard
    var minHeight: CGFloat = 0
    var onSendReport: () -> Void = {}

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            HStack(spacing: OttoSpace.near) {
                OttoText(head, .label, color: OttoColors.muted)
                Spacer(minLength: 0)
                OttoText(source, .small, color: OttoColors.muted)
            }
            switch card {
            case let .code(code, meaning, pendingOnly): CodeFace(code: code, meaning: meaning, pendingOnly: pendingOnly)
            case let .gauge(name, reading): GaugeFace(name: name, reading: reading)
            case let .logbook(log, lit): LogbookFace(log: log, lit: lit)
            case let .upcoming(services, lit): UpcomingFace(services: services, lit: lit)
            case let .facts(facts): FactsFace(facts: facts)
            case let .freezeFrame(code, meaning, values): FrameFace(code: code, meaning: meaning, values: values)
            case let .guidedTest(code, name, steps, result): GuidedTestFace(code: code, name: name, steps: steps, result: result)
            case let .leakHunt(engine, sketch, caption, spots, sites): LeakHuntFace(engine: engine, sketch: sketch, caption: caption, spots: spots, sites: sites)
            case let .misfire(misfire): MisfireFace(misfire: misfire)
            case let .webPages(shown): WebPagesFace(pages: shown.pages)
            case let .adapter(name, dollars, note, listing): AdapterFace(name: name, dollars: dollars, note: note, listing: listing)
            case let .report(report): ReportFace(report: report, onSend: onSendReport)
            }
        }
        .padding(.top, OttoSpace.gutter)
        .padding([.horizontal, .bottom], CallCardView.sides)
        .frame(maxWidth: .infinity, minHeight: minHeight, alignment: .topLeading)
        .background(OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.tile))
    }

    private static let sides: CGFloat = 18

    private var head: String {
        switch card {
        case .code: Words.cardCodeLabel
        case .gauge: Words.cardLiveLabel
        case .logbook: Words.logbook
        case .upcoming: Words.maintenanceUpcoming
        case let .facts(facts): facts.topic.label
        case .freezeFrame: Words.cardFrameLabel
        case .guidedTest: Words.cardTestLabel
        case .leakHunt: Words.cardLeakLabel
        case .misfire: Words.cardMisfireLabel
        case .webPages: Words.cardPagesLabel
        case .adapter: Words.cardAdapterLabel
        case .report: Words.cardReportLabel
        }
    }

    private var source: String {
        switch card {
        case .code, .freezeFrame, .misfire, .gauge(_, .ended): Words.cardFromTheCar
        case .gauge: Words.cardEachSecond
        case .logbook, .upcoming: Words.cardFromYourLog
        case let .facts(facts): facts.topic.source
        case .guidedTest: Words.cardFromLiveData
        case .leakHunt: Words.cardFromRepairSites
        case .webPages: Words.cardFromTheWeb
        case .adapter: Words.cardWorksWithOtto
        case let .report(report): report.stateWord
        }
    }
}

private struct CodeFace: View {
    let code: String
    let meaning: String
    let pendingOnly: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            HStack(spacing: OttoSpace.near) {
                Punched(icon: .engine, size: CodeFace.glyph)
                    .foregroundStyle(pendingOnly ? OttoColors.ink : OttoColors.fault)
                OttoText(code, OttoType.code.sized(40, line: 44, style: .largeTitle))
            }
            OttoText(meaning, .heading)
        }
    }

    private static let glyph: CGFloat = 28
}

private struct FrameFace: View {
    let code: String
    let meaning: String?
    let values: [ShownFrameValue]

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            OttoText(code, .code)
            if let meaning {
                OttoText(meaning, .heading)
            }
            VStack(alignment: .leading, spacing: 0) {
                ForEach(Array(values.enumerated()), id: \.offset) { index, value in
                    LogRow(ruled: index > 0) {
                        OttoText(value.name, .body)
                            .frame(maxWidth: .infinity, alignment: .leading)
                        if let amount = value.amount {
                            OttoText(amount, .code)
                        } else {
                            OttoText(Words.cardNotRead, .label, color: OttoColors.muted)
                        }
                    }
                }
            }
        }
    }
}

private struct AdapterFace: View {
    let name: String
    let dollars: Int
    let note: String
    let listing: String
    @Environment(\.openURL) private var openURL

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            OttoText(name, .heading)
            OttoText(Words.cardAdapterPrice(dollars), .subtitle)
            OttoText(note, .body, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
            TonalButton(text: Words.cardViewOnAmazon) {
                guard let link = URL(string: listing) else { return }
                openURL(link)
            }
            .environment(\.ottoSurface, .card)
        }
    }
}

private struct GaugeFace: View {
    let name: String
    let reading: ShownGauge

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            HStack(alignment: .bottom, spacing: OttoSpace.near) {
                OttoText(name, .label, color: OttoColors.muted)
                    .frame(maxWidth: .infinity, alignment: .leading)
                switch reading {
                case .notRead: OttoText(Words.cardNotRead, .heading, color: OttoColors.muted)
                case .ended: OttoText(Words.callEnded, .heading, color: OttoColors.muted)
                case let .read(value, unit, _, _, _):
                    HStack(alignment: .bottom, spacing: OttoSpace.tight) {
                        OttoText(value, .figure)
                        OttoText(unit, .subtitle, color: OttoColors.muted)
                    }
                }
            }
            if case let .read(_, unit, low, high, lit) = reading {
                SegmentBar(count: ShownGauge.segments, lit: lit, height: OttoSize.gaugeSegment)
                HStack {
                    OttoText(Words.cardLow("\(low) \(unit)"), .small, color: OttoColors.muted)
                    Spacer(minLength: OttoSpace.near)
                    OttoText(Words.cardHigh("\(high) \(unit)"), .small, color: OttoColors.muted)
                }
            }
        }
    }
}
