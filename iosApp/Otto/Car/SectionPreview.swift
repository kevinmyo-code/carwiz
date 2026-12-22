import SwiftUI

struct SectionPreview: View {
    let section: PrintedScan.Section

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            SectionPreviewHead(head: section.head, note: section.note)
            ForEach(Array(section.rows.enumerated()), id: \.offset) { _, row in
                line(row)
                    .accessibilityElement(children: .combine)
            }
        }
        .padding(.top, OttoSpace.near)
    }

    @ViewBuilder
    private func line(_ row: PrintedScan.Row) -> some View {
        switch row {
        case let .code(code, meaning, tag):
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                HStack(alignment: .firstTextBaseline, spacing: OttoSpace.near) {
                    PaperText(words: code, type: .code, color: OttoColors.onPaper)
                    Spacer(minLength: 0)
                    if let tag {
                        OttoText(tag, .small, color: OttoColors.paperMuted)
                    }
                }
                PaperText(words: meaning, color: OttoColors.onPaper)
            }
        case let .reading(reading):
            HStack(alignment: .firstTextBaseline, spacing: OttoSpace.near) {
                PaperText(words: reading.name)
                Spacer(minLength: 0)
                OttoText(reading.value, .strong, color: OttoColors.onPaper)
            }
        case let .line(text):
            PaperText(words: text, color: OttoColors.onPaper)
        }
    }
}

struct SectionPreviewHead: View {
    let head: String
    let note: String?

    var body: some View {
        PaperText(words: head, type: .strong, color: OttoColors.onPaper)
            .accessibilityAddTraits(.isHeader)
        Rectangle().fill(OttoColors.onPaper).frame(height: OttoStroke.rule)
        if let note {
            PaperText(words: note)
        }
    }
}

struct PaperText: View {
    let words: String
    var type = OttoType.small
    var color = OttoColors.paperMuted

    var body: some View {
        OttoText(words, type, color: color)
            .fixedSize(horizontal: false, vertical: true)
    }
}
