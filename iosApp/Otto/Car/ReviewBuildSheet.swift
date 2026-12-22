import OttoShared
import SwiftUI

struct ReviewBuildSheet: View {
    let sheet: ReadSheetView
    let anotherCar: String?
    let onEdit: (ReadSheetView) -> Void
    let onSave: (ReadSheetView) -> Void
    let onDismiss: () -> Void

    var body: some View {
        let options = sheet.options.map(SheetOption.init(view:))
        Sheet(title: Words.sheetReview, onDismiss: onDismiss) {
            if let anotherCar {
                OttoText(anotherCar, .lead)
                    .fixedSize(horizontal: false, vertical: true)
            }
            OttoText(Words.sheetReviewHelp, .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
            VStack(spacing: 0) {
                ForEach(Array(options.enumerated()), id: \.element.id) { index, option in
                    FactoryOptionRow(option: option) {
                        IconKey(icon: .close, label: Words.sheetRemoveOption(option.name)) {
                            onEdit(sheet.without(at: Int32(index)))
                        }
                    }
                }
            }
            if sheet.leftOut > 0 {
                OttoText(Words.sheetLeftOut(sheet.leftOut), .small, color: OttoColors.muted)
            }
        } buttons: {
            TonalButton(text: Words.cancel, action: onDismiss)
            if anotherCar != nil {
                SolidButton(text: Words.sheetSaveAnyway) { onSave(sheet.asThisCar()) }
            } else {
                SolidButton(text: Words.save, enabled: !options.isEmpty) { onSave(sheet) }
            }
        }
    }
}
