import SwiftUI

private struct CheckDrawnKey: EnvironmentKey {
    static let defaultValue = 1.0
}

private extension EnvironmentValues {
    var checkDrawn: Double {
        get { self[CheckDrawnKey.self] }
        set { self[CheckDrawnKey.self] = newValue }
    }
}

struct StatusFace<Face: View>: View {
    let word: String
    @ViewBuilder let face: Face
    @Environment(\.moves) private var moves

    var body: some View {
        ZStack(alignment: .topLeading) {
            face
                .frame(maxWidth: .infinity, alignment: .leading)
                .transition(change)
                .id(word)
        }
    }

    private var change: AnyTransition {
        guard moves else { return .identity }
        return .asymmetric(
            insertion: .opacity
                .animation(OttoMotion.out(OttoMotion.arrive).delay(OttoMotion.leave))
                .combined(
                    with: .modifier(active: CheckDrawing(drawn: 0), identity: CheckDrawing(drawn: 1))
                        .animation(OttoMotion.inAndOut(OttoMotion.checkDraws).delay(OttoMotion.leave))
                ),
            removal: .leaving(freesItsSpace: true).animation(OttoMotion.out(OttoMotion.leave))
        )
    }
}

struct StatusFill: View {
    let tone: StatusBlock.Tone
    @Environment(\.moves) private var moves

    var body: some View {
        RoundedRectangle(cornerRadius: OttoRadius.block)
            .fill(tone.fill)
            .animation(moves ? OttoMotion.inAndOut(OttoMotion.clear) : nil, value: tone)
    }
}

struct StatusIcon: View {
    let icon: OttoIcon
    @Environment(\.checkDrawn) private var checkDrawn

    var body: some View {
        Punched(icon: icon, size: OttoSize.statusIcon)
            .mask(alignment: .leading) {
                Rectangle().frame(width: OttoSize.statusIcon * (icon == .check ? checkDrawn : 1))
            }
    }
}

private struct CheckDrawing: ViewModifier, Animatable {
    var drawn: Double

    var animatableData: Double {
        get { drawn }
        set { drawn = newValue }
    }

    func body(content: Content) -> some View {
        content.environment(\.checkDrawn, drawn)
    }
}
