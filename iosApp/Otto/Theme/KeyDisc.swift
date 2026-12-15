import SwiftUI

enum KeyLook {
    case plain
    case selected
    case call
    case hangUp
}

struct KeyDisc: View {
    let icon: OttoIcon
    let look: KeyLook
    let size: CGFloat
    let iconSize: CGFloat
    var enabled = true

    var body: some View {
        ZStack {
            Circle().fill(fill)
            if look == .plain {
                Circle().strokeBorder(OttoColors.bezel, lineWidth: OttoStroke.control)
            }
            Punched(icon: icon, size: iconSize)
                .foregroundStyle(enabled ? ink : OttoColors.line)
        }
        .frame(width: size, height: size)
    }

    private var fill: Color {
        switch look {
        case .plain: OttoColors.key
        case .selected: OttoColors.ink
        case .call: OttoColors.call
        case .hangUp: OttoColors.hangUp
        }
    }

    private var ink: Color {
        switch look {
        case .plain: OttoColors.ink
        case .selected: OttoColors.onInk
        case .call: OttoColors.onCall
        case .hangUp: OttoColors.onHangUp
        }
    }
}
