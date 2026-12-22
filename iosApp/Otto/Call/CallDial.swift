import SwiftUI

struct CallDial: View {
    let thinking: Bool
    @Environment(\.moves) private var moves
    @Environment(\.callGrowth) private var growth
    @State private var turn: DialTurn

    init(thinking: Bool) {
        self.thinking = thinking
        let now = Date()
        _turn = State(initialValue: DialTurn.atRest(at: now).changed(thinking: thinking, at: now))
    }

    var body: some View {
        GeometryReader { own in
            let home = own.frame(in: .named(CallStage.coordinates))
            let place = growth.dial(at: home)
            dial(size: place.width)
                .position(x: place.midX - home.minX, y: place.midY - home.minY)
        }
        .frame(width: OttoSize.callDial, height: OttoSize.callDial)
        .opacity(growth.dialShown)
        .onChange(of: thinking) { turn = turn.changed(thinking: thinking, at: Date()) }
        .accessibilityHidden(true)
    }

    private func dial(size: CGFloat) -> some View {
        MotionClock(restsAt: turn.restsAt) { now in
            Punched(icon: .dial, size: size)
                .foregroundStyle(OttoColors.onCall)
                .rotationEffect(.degrees(moves ? turn.angle(at: now) : 0))
        }
    }
}
