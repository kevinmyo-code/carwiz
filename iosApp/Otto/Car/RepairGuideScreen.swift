import SwiftUI

struct RepairGuideScreen: View {
    let car: GarageShown.Car
    let guide: RepairGuide
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            TopBar(onBack: onBack) {
                Spacer(minLength: 0)
            }
            ScreenTitle(guide.title, line: car.name)
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.apart) {
                    Block(head: RepairGuideWords.signs) {
                        OttoText(guide.signs, .body)
                            .fixedSize(horizontal: false, vertical: true)
                        OttoText(RepairGuideWords.effort(guide), .strong)
                    }
                    if !guide.cautions.isEmpty {
                        ListedBlock(head: RepairGuideWords.cautions, lines: guide.cautions, numbered: false)
                    }
                    ListedBlock(head: RepairGuideWords.tools, lines: guide.tools.isEmpty ? [RepairGuideWords.noTools] : guide.tools, numbered: false)
                    ListedBlock(head: RepairGuideWords.parts, lines: guide.parts.isEmpty ? [RepairGuideWords.noParts] : guide.parts, numbered: false)
                    ListedBlock(head: RepairGuideWords.steps, lines: guide.steps, numbered: true)
                    OttoText(RepairGuideWords.askOtto, .body, color: OttoColors.muted)
                        .fixedSize(horizontal: false, vertical: true)
                        .padding(.horizontal, OttoSpace.row)
                    SwiftUI.Link(destination: guide.source) {
                        OttoText(RepairGuideWords.source + ": " + (guide.source.host() ?? guide.source.absoluteString), .small, color: OttoColors.muted)
                            .underline()
                    }
                    .padding(.horizontal, OttoSpace.row)
                }
                .padding(.horizontal, OttoSpace.edge)
                .padding(.bottom, OttoSpace.section)
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }
}

private struct ListedBlock: View {
    let head: String
    let lines: [String]
    let numbered: Bool

    var body: some View {
        Block(head: head) {
            ForEach(Array(lines.enumerated()), id: \.offset) { at, line in
                HStack(alignment: .firstTextBaseline, spacing: OttoSpace.near) {
                    OttoText(numbered ? "\(at + 1)." : "•", .strong, color: OttoColors.muted)
                    OttoText(line, .body)
                        .fixedSize(horizontal: false, vertical: true)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
            }
        }
    }
}
