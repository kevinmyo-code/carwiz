import SwiftUI

struct LogbookTableBlock: View {
    let table: Logbook.Table
    let onOpen: (LoggedService.Stored) -> Void
    @Environment(\.dynamicTypeSize) private var textSize

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            head
            ForEach(Array(table.lines.enumerated()), id: \.offset) { index, line in
                if ruled(index) {
                    RowRule()
                }
                lineView(line)
            }
        }
        .padding(.horizontal, OttoSpace.block)
        .padding(.top, OttoSpace.row)
        .padding(.bottom, OttoSpace.tight)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.block))
        .environment(\.ottoSurface, .card)
    }

    private var stacked: Bool {
        textSize > .large
    }

    private func ruled(_ index: Int) -> Bool {
        index > 0 && !table.lines[index].isYear && !table.lines[index - 1].isYear
    }

    private var head: some View {
        VStack(spacing: 0) {
            if !stacked {
                HStack(spacing: OttoSpace.near) {
                    headText(LogbookWords.dateLabel).frame(width: LogbookTableBlock.dateWidth, alignment: .leading)
                    headText(LogbookWords.mileageLabel).frame(width: LogbookTableBlock.milesWidth, alignment: .trailing)
                    headText(LogbookWords.descriptionLabel).frame(maxWidth: .infinity, alignment: .leading)
                    if table.showsCost {
                        headText(LogbookWords.costLabel)
                    }
                }
                .padding(.bottom, OttoSpace.near)
            }
            Rectangle().fill(OttoColors.ink).frame(height: OttoStroke.control)
        }
    }

    private func headText(_ text: String) -> some View {
        OttoText(text, .label, color: OttoColors.muted)
            .lineLimit(1)
    }

    @ViewBuilder
    private func lineView(_ line: Logbook.Line) -> some View {
        switch line {
        case let .year(year):
            OttoText(String(year), .label)
                .padding(.top, OttoSpace.block)
                .padding(.bottom, OttoSpace.tight)
                .accessibilityAddTraits(.isHeader)
        case let .service(entry):
            Button {
                if let stored = entry.stored {
                    onOpen(stored)
                }
            } label: {
                row(day: LogbookWords.done(entry.done), distance: entry.distance, cost: entry.details.costCents) {
                    OttoText(CarLogWords.work(entry.work), .strong)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .buttonStyle(.plain)
        case let .codes(found):
            row(day: LogbookWords.day(found.at), distance: found.distance, cost: nil) {
                tagged(LogbookWords.codeTag, tone: .alert, codes: found.codes, type: LogbookTableBlock.cellCode)
            }
        case let .clear(cleared, end):
            row(day: LogbookWords.day(cleared.at), distance: cleared.distance, cost: nil) {
                VStack(alignment: .leading, spacing: OttoSpace.lines) {
                    tagged(LogbookWords.clearTag, tone: .neutral, codes: cleared.codes, type: .body)
                    if let line = LogbookWords.clearLine(end) {
                        OttoText(line, .small, color: OttoColors.muted)
                    }
                }
            }
        }
    }

    private func row<What: View>(day: String, distance: Int?, cost: Int64?, @ViewBuilder what: () -> What) -> some View {
        let date = OttoText(day, .body, color: OttoColors.muted)
        let miles = OttoText(distance.map(AboutCarWords.distance) ?? "", LogbookTableBlock.cellCode)
        let price = OttoText(cost.map(LogbookWords.cost) ?? "", LogbookTableBlock.cellCode)
        let work = what()
        return Group {
            if stacked {
                VStack(alignment: .leading, spacing: OttoSpace.tight) {
                    HStack(alignment: .firstTextBaseline, spacing: OttoSpace.row) {
                        date
                        miles
                        Spacer(minLength: 0)
                        if table.showsCost {
                            price
                        }
                    }
                    work
                }
            } else {
                HStack(alignment: .firstTextBaseline, spacing: OttoSpace.near) {
                    date
                        .frame(width: LogbookTableBlock.dateWidth, alignment: .leading)
                        .fixedSize(horizontal: false, vertical: true)
                    miles
                        .frame(width: LogbookTableBlock.milesWidth, alignment: .trailing)
                    work
                        .frame(maxWidth: .infinity, alignment: .leading)
                    if table.showsCost {
                        price
                    }
                }
            }
        }
        .padding(.vertical, OttoSpace.row)
        .frame(maxWidth: .infinity, minHeight: OttoSize.touch, alignment: .leading)
        .contentShape(Rectangle())
        .accessibilityElement(children: .combine)
    }

    private func tagged(_ tag: String, tone: Chip.Tone, codes: [String], type: OttoType) -> some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: OttoSpace.near) {
                Chip(text: tag, tone: tone)
                OttoText(codes.joined(separator: ", "), type)
            }
            VStack(alignment: .leading, spacing: OttoSpace.tight) {
                Chip(text: tag, tone: tone)
                OttoText(codes.joined(separator: ", "), type)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
    }

    private static let cellCode = OttoType.code.sized(15, line: 22)
    private static let dateWidth: CGFloat = 64
    private static let milesWidth: CGFloat = 72
}
