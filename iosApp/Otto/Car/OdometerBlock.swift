import SwiftUI

struct OdometerBlock: View {
    let odometer: AboutCar.Odometer?
    let outvoted: AboutCar.Odometer?
    let notReported: Bool
    let onUpdate: () -> Void

    var body: some View {
        Block(head: AboutCarWords.odometerLabel, spacing: OttoSpace.lines) {
            if let odometer, odometer.old {
                Banner(title: MaintenanceWords.odometerOld(odometer), line: MaintenanceWords.odometerSource(odometer)) {
                    SolidButton(text: MaintenanceWords.odometerUpdate, wide: false, action: onUpdate)
                }
            } else if let odometer {
                HStack(spacing: OttoSpace.row) {
                    VStack(alignment: .leading, spacing: OttoSpace.lines) {
                        OttoText(AboutCarWords.odometer(odometer), .title)
                        OttoText(MaintenanceWords.odometerSource(odometer), .small, color: OttoColors.muted)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .accessibilityElement(children: .combine)
                    TonalButton(text: MaintenanceWords.odometerUpdate, wide: false, action: onUpdate)
                }
                if let outvoted {
                    OttoText(Words.odometerCarWins(AboutCarWords.odometer(outvoted)), .small, color: OttoColors.muted)
                        .fixedSize(horizontal: false, vertical: true)
                }
                if odometer.source == .estimated {
                    OttoText(Words.odometerEstimatedWhy, .small, color: OttoColors.muted)
                        .fixedSize(horizontal: false, vertical: true)
                }
            } else {
                OttoText(notReported ? MaintenanceWords.odometerNotReported : MaintenanceWords.odometerUnknown, .body)
                    .fixedSize(horizontal: false, vertical: true)
                TonalButton(text: MaintenanceWords.odometerAdd, action: onUpdate)
                    .padding(.top, OttoSpace.near)
            }
        }
    }
}
