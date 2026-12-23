import SwiftUI

struct NotOwnCarBlocks: View {
    let home: GarageShown.Home
    let check: CheckShown
    let scan: GarageShown.Scan
    let checkActions: CarCheckActions

    var body: some View {
        if case .another = home {
            CarCheckBlocks(check: check, scan: scan, actions: checkActions)
        } else {
            NoteBlock(word: HomeWords.noCar, line: HomeWords.noCarLine)
        }
    }
}

private struct NoteBlock: View {
    let word: String
    let line: String

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.tight) {
            OttoText(word, .subtitle)
                .accessibilityAddTraits(.isHeader)
            OttoText(line, .body, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.vertical, OttoSpace.block)
        .padding(.horizontal, StatusBlock.sides)
        .background(OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.block))
        .accessibilityElement(children: .combine)
    }
}
