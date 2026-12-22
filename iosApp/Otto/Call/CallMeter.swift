import SwiftUI

struct CallMeter: View {
    enum Surface {
        case call
        case page
    }

    let motion: MeterMotion
    var surface = Surface.call
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var since = Date()

    var body: some View {
        TimelineView(.animation(paused: reduceMotion || motion == .still)) { context in
            let seconds = context.date.timeIntervalSince(since)
            HStack(spacing: OttoSpace.tight) {
                ForEach(0..<CallMeter.segments, id: \.self) { segment in
                    Capsule()
                        .fill(surface.fill)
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
            guard millis < 1000 else { return surface.dim }
            return swing(from: surface.dim, millis, half: 250)
        case .talking:
            let beat = CallMeter.beatLength(segment)
            return swing(from: CallMeter.talkingFloor, millis + Double(CallMeter.beatStart(segment)), half: Double(beat / 2))
        case .listening:
            guard CallMeter.listeningSegments.contains(segment) else { return surface.dim }
            return swing(from: 0.3, millis, half: 800)
        case .thinking:
            let offEdge = CallMeter.sweepWidth + 0.5
            let sweep = millis.truncatingRemainder(dividingBy: 1800) / 1800
            let centre = sweep * (Double(CallMeter.segments - 1) + 2 * offEdge) - offEdge
            return abs(Double(segment) - centre) <= CallMeter.sweepWidth ? 1 : surface.dim
        case .still:
            return surface.dim
        }
    }

    private func swing(from floor: Double, _ millis: Double, half: Double) -> Double {
        let place = millis.truncatingRemainder(dividingBy: 2 * half)
        let rising = place < half ? place / half : 2 - place / half
        return floor + (1 - floor) * FastOutSlowIn.value(rising)
    }

    private func still(_ segment: Int) -> Double {
        switch motion {
        case .talking: segment < CallMeter.talkingLit ? 1 : surface.dim
        case .listening: CallMeter.listeningSegments.contains(segment) ? 1 : surface.dim
        case .thinking: CallMeter.thinkingSegments.contains(segment) ? 1 : surface.dim
        case .ringing, .still: surface.dim
        }
    }

    private static func beatLength(_ segment: Int) -> Int {
        800 + segment * 211 % 501
    }

    private static func beatStart(_ segment: Int) -> Int {
        segment * 389 % beatLength(segment)
    }

    private static let segments = 24
    private static let talkingFloor = 0.2
    private static let talkingLit = 15
    private static let sweepWidth = 1.0
    private static let listeningSegments = 9...14
    private static let thinkingSegments: Set<Int> = [4, 12, 20]
}

private extension CallMeter.Surface {
    var fill: Color {
        switch self {
        case .call: OttoColors.onCall
        case .page: OttoColors.ink
        }
    }

    var dim: Double {
        switch self {
        case .call: 0.3
        case .page: 0.16
        }
    }
}
