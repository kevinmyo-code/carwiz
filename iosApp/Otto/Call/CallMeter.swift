import SwiftUI

struct CallMeter: View {
    let motion: MeterMotion
    let lit: Color
    @Environment(\.moves) private var moves
    @State private var levels: MeterLevels

    init(motion: MeterMotion, lit: Color = OttoColors.onCall, dim: Double = MeterLevels.dimOnJade) {
        self.motion = motion
        self.lit = lit
        _levels = State(initialValue: MeterLevels(motion, since: Date(), dim: dim))
    }

    var body: some View {
        MotionClock(restsAt: levels.restsAt) { now in
            HStack(spacing: OttoSpace.tight) {
                ForEach(0..<MeterLevels.segments, id: \.self) { segment in
                    Capsule()
                        .fill(lit)
                        .opacity(moves ? levels.level(segment, at: now) : levels.still(segment))
                }
            }
            .frame(height: OttoSize.segment)
        }
        .onChange(of: motion) { levels = levels.changed(to: motion, at: Date()) }
        .accessibilityHidden(true)
    }
}
