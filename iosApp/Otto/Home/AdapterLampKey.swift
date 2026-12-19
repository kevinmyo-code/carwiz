import SwiftUI

struct AdapterLampKey: View {
    let lamp: GarageShown.Lamp
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Punched(icon: .link)
                .foregroundStyle(look.icon)
                .overlay(alignment: .topLeading) {
                    if let lit = look.lamp {
                        Lamp(color: lit)
                            .offset(x: -2, y: -2)
                    }
                }
                .frame(width: OttoSize.touch, height: OttoSize.touch)
        }
        .accessibilityLabel(GarageWords.lamp(lamp))
    }

    private var look: (icon: Color, lamp: Color?) {
        switch lamp {
        case .connected:
            return (OttoColors.ink, OttoColors.ink)
        case .waiting:
            return (OttoColors.muted, OttoColors.muted)
        case .noAdapter, .stopped:
            return (OttoColors.muted, nil)
        }
    }
}
