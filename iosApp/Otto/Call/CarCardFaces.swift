import SwiftUI

struct LogbookFace: View {
    let log: [LoggedService]
    let lit: Int

    var body: some View {
        if log.isEmpty {
            OttoText(Words.cardServiceEmpty, .heading, color: OttoColors.muted)
        }
        LitFirst(items: log, lit: lit) { entry, ruled in
            LogRow(ruled: ruled) {
                LogLine(entry: entry)
            }
        }
    }
}

struct UpcomingFace: View {
    let services: [ShownUpcoming]
    let lit: Int

    var body: some View {
        LitFirst(items: services, lit: lit) { service, ruled in
            if let due = service.due {
                DueRow(due: due, ruled: ruled)
            } else {
                DueRow(noRecord: service.item, ruled: ruled)
            }
        }
    }
}

private struct LitFirst<Item, Row: View>: View {
    let items: [Item]
    let lit: Int
    @ViewBuilder let row: (Item, Bool) -> Row

    var body: some View {
        if lit > 0 {
            rows(items.prefix(lit))
                .padding(.horizontal, OttoSpace.row)
                .background(OttoColors.sunk, in: RoundedRectangle(cornerRadius: OttoRadius.tile))
        }
        if items.count > lit {
            rows(items.dropFirst(lit))
        }
    }

    private func rows(_ shown: ArraySlice<Item>) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            ForEach(Array(shown.enumerated()), id: \.offset) { index, item in
                row(item, index > 0)
            }
        }
    }
}

struct FactsFace: View {
    let facts: ShownFacts

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            OttoText(facts.title, .heading)
                .fixedSize(horizontal: false, vertical: true)
            VStack(alignment: .leading, spacing: 0) {
                ForEach(Array(facts.lines.enumerated()), id: \.offset) { _, line in
                    switch line {
                    case let .fact(name, value): FactRow(name: name, value: value)
                    case let .point(number, title, detail): NumberedRow(number: number, title: title, detail: detail, ruled: true)
                    }
                }
            }
            if let note = facts.note {
                OttoText(note, .small, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
    }
}
