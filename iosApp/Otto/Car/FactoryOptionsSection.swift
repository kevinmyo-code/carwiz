import SwiftUI

struct FactoryOptionsSection: View {
    let options: [SheetOption]
    let onOpen: (OptionsSheet) -> Void

    var body: some View {
        if options.isEmpty {
            Block(head: Words.sheetCard, spacing: OttoSpace.row) {
                OttoText(Words.sheetAddHelp, .body)
                    .fixedSize(horizontal: false, vertical: true)
                TonalButton(text: Words.sheetAdd) { onOpen(.add) }
            }
        } else {
            Block(head: Words.sheetCard, spacing: 0) {
                ForEach(Array(options.prefix(FactoryOptionsSection.first))) { option in
                    FactoryOptionRow(option: option)
                }
                RowRule()
                OttoText(Words.sheetAsBuilt, .small, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.top, OttoSpace.near)
                more
                    .padding(.leading, -OttoSpace.row)
            }
        }
    }

    @ViewBuilder private var more: some View {
        if options.count > FactoryOptionsSection.first {
            TextButton(text: Words.sheetSeeAll(options.count)) { onOpen(.all) }
        } else {
            TextButton(text: Words.sheetRemove) { onOpen(.askToRemove) }
        }
    }

    private static let first = 4
}
