import SwiftUI

struct CallMeter: View {
    let motion: MeterMotion
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var since = Date()

    var body: some View {
        TimelineView(.animation(paused: reduceMotion || motion == .still)) { context in
            let seconds = context.date.timeIntervalSince(since)
            HStack(spacing: CallMeter.gap) {
                ForEach(0..<CallMeter.ticks, id: \.self) { tick in
                    Tick()
                        .fill(OttoColors.ink)
                        .opacity(reduceMotion ? still(tick) : lit(tick, seconds * 1000))
                }
            }
            .padding(.horizontal, CallMeter.side)
            .frame(height: CallMeter.height)
        }
        .onChange(of: motion) { since = Date() }
        .accessibilityHidden(true)
    }

    private func lit(_ tick: Int, _ millis: Double) -> Double {
        switch motion {
        case .ringing:
            guard millis < 1000 else { return CallMeter.dim }
            return swing(from: CallMeter.dim, millis, half: 250)
        case .talking:
            let beat = CallMeter.beatLength(tick)
            return swing(from: CallMeter.talkingFloor, millis + Double(CallMeter.beatStart(tick)), half: Double(beat / 2))
        case .listening:
            guard CallMeter.listeningTicks.contains(tick) else { return CallMeter.dim }
            return swing(from: 0.3, millis, half: 800)
        case .thinking:
            let offEdge = CallMeter.sweepWidth + 0.5
            let sweep = millis.truncatingRemainder(dividingBy: 1800) / 1800
            let centre = sweep * (Double(CallMeter.ticks - 1) + 2 * offEdge) - offEdge
            return abs(Double(tick) - centre) <= CallMeter.sweepWidth ? 1 : CallMeter.dim
        case .still:
            return CallMeter.dim
        }
    }

    private func swing(from floor: Double, _ millis: Double, half: Double) -> Double {
        let place = millis.truncatingRemainder(dividingBy: 2 * half)
        let rising = place < half ? place / half : 2 - place / half
        return floor + (1 - floor) * FastOutSlowIn.value(rising)
    }

    private func still(_ tick: Int) -> Double {
        switch motion {
        case .talking: tick < CallMeter.talkingLit ? 1 : CallMeter.dim
        case .listening: CallMeter.listeningTicks.contains(tick) ? 1 : CallMeter.dim
        case .thinking: CallMeter.thinkingTicks.contains(tick) ? 1 : CallMeter.dim
        case .ringing, .still: CallMeter.dim
        }
    }

    private static func beatLength(_ tick: Int) -> Int {
        800 + tick * 211 % 501
    }

    private static func beatStart(_ tick: Int) -> Int {
        tick * 389 % beatLength(tick)
    }

    private static let ticks = 24
    private static let height: CGFloat = 12
    private static let gap: CGFloat = 3
    private static let side: CGFloat = 3
    private static let dim = 0.16
    private static let talkingFloor = 0.2
    private static let talkingLit = 15
    private static let sweepWidth = 1.0
    private static let listeningTicks = 9...14
    private static let thinkingTicks: Set<Int> = [4, 12, 20]
}

private struct Tick: Shape {
    func path(in rect: CGRect) -> Path {
        let lean = rect.height * tan(14 * .pi / 180) / 2
        var path = Path()
        path.move(to: CGPoint(x: rect.minX + lean, y: rect.minY))
        path.addLine(to: CGPoint(x: rect.maxX + lean, y: rect.minY))
        path.addLine(to: CGPoint(x: rect.maxX - lean, y: rect.maxY))
        path.addLine(to: CGPoint(x: rect.minX - lean, y: rect.maxY))
        path.closeSubpath()
        return path
    }
}
