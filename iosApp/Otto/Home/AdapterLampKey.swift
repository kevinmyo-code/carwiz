import SwiftUI

struct AdapterLampKey: View {
    let lamp: GarageShown.Lamp
    let connecting: Bool
    let action: () -> Void
    @Environment(\.moves) private var moves
    @State private var since = Date()

    var body: some View {
        Button(action: action) {
            icon
                .overlay(alignment: .topLeading) {
                    if let lit = look.lamp {
                        Lamp(color: lit)
                            .offset(x: -2, y: -2)
                            .transition(lampChange)
                    }
                }
                .frame(width: OttoSize.touch, height: OttoSize.touch)
        }
        .onChange(of: connecting) { since = Date() }
        .accessibilityLabel(GarageWords.lamp(lamp))
    }

    private var icon: some View {
        MotionClock(restsAt: reaching ? nil : since) { now in
            ZStack {
                Punched(icon: .linkBox)
                Punched(icon: .linkInnerArc)
                    .opacity(light(.inner, at: now))
                Punched(icon: .linkOuterArc)
                    .opacity(light(.outer, at: now))
            }
            .foregroundStyle(look.icon)
            .animation(moves && !connecting ? OttoMotion.out(OttoMotion.arrive) : nil, value: reaching)
        }
    }

    private var reaching: Bool {
        moves && connecting
    }

    private func light(_ arc: ArcLight, at now: Date) -> Double {
        reaching ? arc.level(after: now.timeIntervalSince(since)) : 1
    }

    private var lampChange: AnyTransition {
        guard moves else { return .identity }
        return .asymmetric(
            insertion: .opacity.animation(OttoMotion.out(OttoMotion.arrive)),
            removal: .leaving().animation(OttoMotion.out(OttoMotion.leave))
        )
    }

    private var look: (icon: Color, lamp: Color?) {
        switch lamp {
        case .connected:
            return (OttoColors.ink, OttoColors.ink)
        case .waiting:
            return (OttoColors.muted, reaching ? nil : OttoColors.muted)
        case .noAdapter, .stopped:
            return (OttoColors.muted, nil)
        }
    }
}
