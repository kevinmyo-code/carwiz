import OttoShared
import SwiftUI

enum OptionsSheet {
    case add
    case all
    case askToRemove
}

struct BuildSheetActions {
    let synced: Bool
    let anotherCar: (ReadSheetView) -> String?
    let onSave: (ReadSheetView) -> Void
    let onRemove: () -> Void

    static let ignored = BuildSheetActions(synced: false, anotherCar: { _ in nil }, onSave: { _ in }, onRemove: {})
}

struct FactoryOptionsSheets: View {
    let open: OptionsSheet
    let options: [SheetOption]
    let actions: BuildSheetActions
    let onOpen: (OptionsSheet?) -> Void

    var body: some View {
        switch open {
        case .add:
            AddBuildSheet(actions: actions, onDismiss: { onOpen(nil) })
        case .all:
            AllOptionsSheet(options: options, onRemove: { onOpen(.askToRemove) }, onDismiss: { onOpen(nil) })
        case .askToRemove:
            ConfirmSheet(
                title: Words.sheetRemoveAsk,
                message: Words.sheetRemoveBody,
                secondMessage: actions.synced ? Words.deleteOnAllPhones : nil,
                action: Words.delete,
                onConfirm: {
                    onOpen(nil)
                    actions.onRemove()
                },
                onDismiss: { onOpen(nil) }
            )
        }
    }
}

private struct AllOptionsSheet: View {
    let options: [SheetOption]
    let onRemove: () -> Void
    let onDismiss: () -> Void

    var body: some View {
        Sheet(title: Words.sheetCard, onDismiss: onDismiss) {
            OttoText(Words.sheetAsBuilt, .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
            VStack(spacing: 0) {
                ForEach(options) { option in
                    FactoryOptionRow(option: option)
                }
            }
            TextButton(text: Words.sheetRemove, action: onRemove)
                .padding(.leading, -OttoSpace.row)
        } buttons: {
            SolidButton(text: Words.close, action: onDismiss)
        }
    }
}
