import SwiftUI

struct SharedPagePreview: View {
    let printed: PrintedHistory
    let symbol: String

    var body: some View {
        PreviewPaper {
            OttoText(printed.label, .label, color: OttoColors.paperMuted)
            PaperText(words: printed.model, type: .title, color: OttoColors.onPaper)
            ForEach(Array(printed.facts.enumerated()), id: \.offset) { _, fact in
                PaperText(words: fact, color: OttoColors.onPaper)
            }
            if let leftOut = printed.leftOut {
                PaperText(words: leftOut)
            }
            ForEach(Array(printed.sections.enumerated()), id: \.offset) { _, section in
                SectionPreview(section: section)
            }
            if let table = printed.table {
                rows(table)
            }
            if printed.isEmpty {
                PaperText(words: Words.sharePageEmpty)
            }
        }
    }

    private func rows(_ table: PrintedHistory.Table) -> some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            SectionPreviewHead(head: table.head, note: table.note)
            ForEach(Array(table.rows.prefix(SharedPagePreview.shownRows).enumerated()), id: \.offset) { _, line in
                row(line)
                    .accessibilityElement(children: .combine)
            }
            if table.rows.count > SharedPagePreview.shownRows {
                PaperText(words: Words.shareMore(table.rows.count - SharedPagePreview.shownRows))
            }
        }
        .padding(.top, OttoSpace.near)
    }

    private func row(_ line: Logbook.Line) -> some View {
        VStack(alignment: .leading, spacing: OttoSpace.lines) {
            HStack(alignment: .firstTextBaseline, spacing: OttoSpace.near) {
                PaperText(words: ShareHistoryWords.when(line, symbol: symbol))
                Spacer(minLength: 0)
                OttoText(ShareHistoryWords.cost(line), .small, color: OttoColors.onPaper)
            }
            PaperText(words: ShareHistoryWords.tagged(line), type: .strong, color: OttoColors.onPaper)
            if let under = ShareHistoryWords.under(line) {
                PaperText(words: under)
            }
        }
    }

    private static let shownRows = 3
}
