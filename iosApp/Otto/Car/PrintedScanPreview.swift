import SwiftUI

struct PrintedScanPreview: View {
    let printed: PrintedScan

    var body: some View {
        PreviewPaper {
            OttoText(printed.label, .label, color: OttoColors.paperMuted)
            PaperText(words: printed.model, type: .title, color: OttoColors.onPaper)
            ForEach(Array(printed.facts.enumerated()), id: \.offset) { _, fact in
                PaperText(words: fact)
            }
            PaperText(words: printed.source)
            ForEach(Array(printed.sections.enumerated()), id: \.offset) { _, section in
                SectionPreview(section: section)
            }
        }
    }
}
