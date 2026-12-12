import SwiftUI

enum KeyLook {
    case plain
    case selected
    case call
    case hangUp
}

struct KeyDisc: View {
    let symbol: String
    let look: KeyLook
    let size: CGFloat
    let iconSize: CGFloat
    var turned: Angle = .zero

    var body: some View {
        ZStack {
            Circle().fill(fill)
            if look == .plain {
                Circle().strokeBorder(OttoColors.bezel, lineWidth: 1.5)
            }
            Image(systemName: symbol)
                .font(.system(size: iconSize, weight: .regular))
                .rotationEffect(turned)
                .foregroundStyle(icon)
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

    private var icon: Color {
        switch look {
        case .plain: OttoColors.ink
        case .selected: OttoColors.onInk
        case .call: OttoColors.onCall
        case .hangUp: OttoColors.onHangUp
        }
    }
}
