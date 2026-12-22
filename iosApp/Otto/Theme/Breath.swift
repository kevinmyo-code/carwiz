import SwiftUI

enum Breath {
    static func level(after seconds: Double, lowest: Double) -> Double {
        let place = max(0, seconds).truncatingRemainder(dividingBy: OttoMotion.loop) / OttoMotion.loop * 2
        return 1 - (1 - lowest) * FastOutSlowIn.value(place < 1 ? place : 2 - place)
    }
}

struct Breathing: ViewModifier {
    let lowest: Double
    @Environment(\.moves) private var moves
    @State private var since = Date()

    func body(content: Content) -> some View {
        MotionClock(restsAt: nil) { now in
            content.opacity(moves ? Breath.level(after: now.timeIntervalSince(since), lowest: lowest) : 1)
        }
    }
}
