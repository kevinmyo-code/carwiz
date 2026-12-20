import SwiftUI

struct TickBox: View {
    let ticked: Bool
    let label: String
    let onTick: () -> Void

    var body: some View {
        Button {
            if !ticked {
                onTick()
            }
        } label: {
            ZStack {
                if ticked {
                    Circle()
                        .fill(OttoColors.ink)
                    Punched(icon: .check, size: TickBox.mark)
                        .foregroundStyle(OttoColors.onInk)
                } else {
                    Circle()
                        .strokeBorder(OttoColors.ink, lineWidth: OttoStroke.ring)
                }
            }
            .frame(width: OttoSize.tickBox, height: OttoSize.tickBox)
            .frame(width: OttoSize.touch, height: OttoSize.touch)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
        .accessibilityAddTraits(ticked ? .isSelected : [])
    }

    private static let mark: CGFloat = 18
}
