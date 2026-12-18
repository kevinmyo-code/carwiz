import SwiftUI

struct IconKey: View {
    let icon: OttoIcon
    let label: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Punched(icon: icon)
                .foregroundStyle(OttoColors.ink)
                .frame(width: OttoSize.touch, height: OttoSize.touch)
        }
        .accessibilityLabel(label)
    }
}
