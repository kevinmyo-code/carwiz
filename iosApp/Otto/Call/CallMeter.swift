import SwiftUI

struct CallMeter: View {
    let motion: MeterMotion
    @Environment(\.moves) private var moves
    @State private var levels: MeterLevels

    init(motion: MeterMotion) {
        self.motion = motion
        _levels = State(initialValue: MeterLevels(motion, since: Date()))
    }

    var body: some View {
        MotionClock(restsAt: levels.restsAt) { now in
            HStack(spacing: OttoSpace.tight) {
                ForEach(0..<MeterLevels.segments, id: \.self) { segment in
                    Capsule()
                        .fill(OttoColors.onCall)
                        .opacity(moves ? levels.level(segment, at: now) : levels.still(segment))
                }
            }
            .frame(height: OttoSize.segment)
        }
        .onChange(of: motion) { levels = levels.changed(to: motion, at: Date()) }
        .accessibilityHidden(true)
    }
}
