import SwiftUI

struct SharedPagePreview: View {
    let model: String
    let logbook: SharedLogbook
    let symbol: String
    let shared: Date

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            OttoText(ShareLogbookWords.pageLabel, .label, color: OttoColors.paperMuted)
            OttoText(model, .title, color: OttoColors.onPaper)
                .fixedSize(horizontal: false, vertical: true)
            OttoText(ShareLogbookWords.vinLine(logbook.vin), .small, color: OttoColors.paperMuted)
            OttoText(ShareLogbookWords.facts(logbook, symbol: symbol, shared: shared), .small, color: OttoColors.paperMuted)
                .fixedSize(horizontal: false, vertical: true)
            Rectangle().fill(OttoColors.paperRule).frame(height: OttoStroke.rule)
            rows
        }
        .padding(OttoSpace.gutter)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(OttoColors.paper, in: RoundedRectangle(cornerRadius: OttoRadius.paper))
        .padding(OttoSpace.edge)
        .background(OttoColors.sunk, in: RoundedRectangle(cornerRadius: OttoRadius.paperPanel))
        .accessibilityElement(children: .combine)
    }

    @ViewBuilder
    private var rows: some View {
        let lines = logbook.rows
        if lines.isEmpty {
            OttoText(ShareLogbookWords.noEntries, .small, color: OttoColors.paperMuted)
        } else {
            ForEach(Array(lines.prefix(SharedPagePreview.shownRows).enumerated()), id: \.offset) { _, line in
                row(line)
            }
            if lines.count > SharedPagePreview.shownRows {
                OttoText(ShareLogbookWords.more(lines.count - SharedPagePreview.shownRows), .small, color: OttoColors.paperMuted)
            }
        }
    }

    private func row(_ line: Logbook.Line) -> some View {
        VStack(alignment: .leading, spacing: OttoSpace.lines) {
            OttoText(ShareLogbookWords.when(line, symbol: symbol), .small, color: OttoColors.paperMuted)
            OttoText(ShareLogbookWords.tagged(line), .strong, color: OttoColors.onPaper)
                .fixedSize(horizontal: false, vertical: true)
        }
    }

    private static let shownRows = 3
}
