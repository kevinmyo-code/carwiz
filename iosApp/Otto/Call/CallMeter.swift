import SwiftUI

struct CallMeter: View {
    let motion: MeterMotion
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var since = Date()

    var body: some View {
        TimelineView(.animation(paused: reduceMotion || motion == .still)) { context in
            let seconds = context.date.timeIntervalSince(since)
            HStack(spacing: OttoSpace.tight) {
                ForEach(0..<CallMeter.segments, id: \.self) { segment in
                    Capsule()
                        .fill(OttoColors.onCall)
                        .opacity(reduceMotion ? still(segment) : lit(segment, seconds * 1000))
                }
            }
            .frame(height: OttoSize.segment)
        }
        .onChange(of: motion) { since = Date() }
        .accessibilityHidden(true)
    }

    private func lit(_ segment: Int, _ millis: Double) -> Double {
        switch motion {
        case .ringing:
            guard millis < 1000 else { return CallMeter.dim }
            return swing(from: CallMeter.dim, millis, half: 250)
        case .talking:
            let beat = CallMeter.beatLength(segment)
            return swing(from: CallMeter.talkingFloor, millis + Double(CallMeter.beatStart(segment)), half: Double(beat / 2))
        case .listening:
            guard CallMeter.listeningSegments.contains(segment) else { return CallMeter.dim }
            return swing(from: 0.3, millis, half: 800)
        case .thinking:
            let offEdge = CallMeter.sweepWidth + 0.5
            let sweep = millis.truncatingRemainder(dividingBy: 1800) / 1800
            let centre = sweep * (Double(CallMeter.segments - 1) + 2 * offEdge) - offEdge
            return abs(Double(segment) - centre) <= CallMeter.sweepWidth ? 1 : CallMeter.dim
        case .still:
            return CallMeter.dim
        }
    }

    private func swing(from floor: Double, _ millis: Double, half: Double) -> Double {
        let place = millis.truncatingRemainder(dividingBy: 2 * half)
        let rising = place < half ? place / half : 2 - place / half
        return floor + (1 - floor) * FastOutSlowIn.value(rising)
    }

    private func still(_ segment: Int) -> Double {
        switch motion {
        case .talking: segment < CallMeter.talkingLit ? 1 : CallMeter.dim
        case .listening: CallMeter.listeningSegments.contains(segment) ? 1 : CallMeter.dim
        case .thinking: CallMeter.thinkingSegments.contains(segment) ? 1 : CallMeter.dim
        case .ringing, .still: CallMeter.dim
        }
    }

    private static func beatLength(_ segment: Int) -> Int {
        800 + segment * 211 % 501
    }

    private static func beatStart(_ segment: Int) -> Int {
        segment * 389 % beatLength(segment)
    }

    private static let segments = 24
    private static let dim = 0.3
    private static let talkingFloor = 0.2
    private static let talkingLit = 15
    private static let sweepWidth = 1.0
    private static let listeningSegments = 9...14
    private static let thinkingSegments: Set<Int> = [4, 12, 20]
}
