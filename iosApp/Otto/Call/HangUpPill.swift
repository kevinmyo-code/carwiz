import SwiftUI

struct HangUpPill: View {
    let label: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: OttoSpace.edge) {
                Punched(icon: .hangUp, size: OttoSize.hangUpIcon)
                OttoText(label, .subtitle, color: OttoColors.hangUp)
                    .lineLimit(1)
            }
            .foregroundStyle(OttoColors.hangUp)
            .frame(maxWidth: .infinity, minHeight: OttoSize.hangUpPill)
            .background(OttoColors.onCall, in: Capsule())
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }
}
