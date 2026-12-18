import SwiftUI

struct AnotherCarRow: View {
    let selected: Bool
    let enabled: Bool
    let onPick: () -> Void

    var body: some View {
        Button(action: onPick) {
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                HStack(spacing: OttoSpace.near) {
                    OttoText(GarageWords.anotherCar, .subtitle, color: enabled ? OttoColors.ink : OttoColors.muted)
                    if selected {
                        Chip(text: "Selected", tone: .selected)
                    }
                }
                OttoText(GarageWords.anotherCarLine, .small, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(OttoSpace.block)
            .background(OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.block))
            .overlay {
                if selected {
                    RoundedRectangle(cornerRadius: OttoRadius.block)
                        .strokeBorder(OttoColors.ink, lineWidth: OttoStroke.selectedRing)
                }
            }
            .contentShape(RoundedRectangle(cornerRadius: OttoRadius.block))
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
    }
}
