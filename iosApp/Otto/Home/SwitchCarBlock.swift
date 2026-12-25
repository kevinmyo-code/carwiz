import SwiftUI

struct SwitchCarBlock: View {
    let car: String
    let onSwitch: () -> Void

    var body: some View {
        HStack(spacing: OttoSpace.near) {
            OttoText(Words.adapterInCar(car), .heading)
                .fixedSize(horizontal: false, vertical: true)
                .frame(maxWidth: .infinity, alignment: .leading)
            SolidButton(text: Words.switchCar, wide: false, action: onSwitch)
        }
        .padding(OttoSpace.block)
        .background(OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.block))
        .environment(\.ottoSurface, .card)
    }
}
