import SwiftUI

struct OdometerSheet: View {
    let last: AboutCar.Odometer?
    let distanceSymbol: String
    let check: (String) -> String
    let onSave: (String) -> Void
    let onDismiss: () -> Void
    @State private var typed = ""

    var body: some View {
        let read = check(typed)
        Sheet(title: MaintenanceWords.odometerSheetTitle, label: AboutCarWords.odometerLabel, onDismiss: onDismiss) {
            OttoText(MaintenanceWords.odometerSheetWhy, .body)
                .fixedSize(horizontal: false, vertical: true)
            Field(
                label: AboutCarWords.odometerLabel,
                text: $typed,
                keyboard: .numberPad,
                unit: distanceSymbol,
                help: OdometerSheet.warning(read),
                wrong: read == "Wrong" ? MaintenanceWords.odometerWrong : nil,
                face: .figure
            )
            if let last {
                OttoText(MaintenanceWords.odometerLast(last), .small, color: OttoColors.muted)
            }
        } buttons: {
            TonalButton(text: MaintenanceWords.odometerNotNow, action: onDismiss)
            SolidButton(text: Words.save, enabled: read != "Wrong" && read != "Empty") { onSave(typed) }
        }
    }

    private static func warning(_ read: String) -> String? {
        switch read {
        case "FarBelowLast": MaintenanceWords.odometerFarBelow
        case "TooFarAboveLast": MaintenanceWords.odometerFarAbove
        default: nil
        }
    }
}
