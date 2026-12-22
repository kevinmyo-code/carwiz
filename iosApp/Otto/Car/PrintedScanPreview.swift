import SwiftUI

struct PrintedScanPreview: View {
    let printed: PrintedScan

    var body: some View {
        PreviewPaper {
            OttoText(printed.label, .label, color: OttoColors.paperMuted)
            wrapping(printed.model, .title, OttoColors.onPaper)
            ForEach(Array(printed.facts.enumerated()), id: \.offset) { _, fact in
                wrapping(fact, .small, OttoColors.paperMuted)
            }
            wrapping(printed.source, .small, OttoColors.paperMuted)
            ForEach(Array(printed.sections.enumerated()), id: \.offset) { _, section in
                block(section)
            }
        }
    }

    private func block(_ section: PrintedScan.Section) -> some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            wrapping(section.head, .strong, OttoColors.onPaper)
                .accessibilityAddTraits(.isHeader)
            Rectangle().fill(OttoColors.onPaper).frame(height: OttoStroke.rule)
            if let note = section.note {
                wrapping(note, .small, OttoColors.paperMuted)
            }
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
                    wrapping(code, .code, OttoColors.onPaper)
                    Spacer(minLength: 0)
                    if let tag {
                        OttoText(tag, .small, color: OttoColors.paperMuted)
                    }
                }
                wrapping(meaning, .small, OttoColors.onPaper)
            }
        case let .reading(reading):
            HStack(alignment: .firstTextBaseline, spacing: OttoSpace.near) {
                wrapping(reading.name, .small, OttoColors.paperMuted)
                Spacer(minLength: 0)
                OttoText(reading.value, .strong, color: OttoColors.onPaper)
            }
        case let .line(text):
            wrapping(text, .small, OttoColors.onPaper)
        }
    }

    private func wrapping(_ words: String, _ type: OttoType, _ color: Color) -> some View {
        OttoText(words, type, color: color)
            .fixedSize(horizontal: false, vertical: true)
    }
}
