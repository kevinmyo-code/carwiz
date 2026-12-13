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
                        .opacity(reduceMotion ? still(tick) : lit(tick, seconds))
                }
            }
            .padding(.horizontal, 3)
            .frame(height: 12)
        }
        .onChange(of: motion) { since = Date() }
        .accessibilityHidden(true)
    }

    private func lit(_ tick: Int, _ seconds: Double) -> Double {
        switch motion {
        case .ringing:
            guard seconds < 1 else { return CallMeter.dim }
            return CallMeter.dim + (1 - CallMeter.dim) * sin(.pi * seconds.truncatingRemainder(dividingBy: 0.5) / 0.5)
        case .talking:
            let period = 0.8 + 0.5 * (Double(tick) * 0.618).truncatingRemainder(dividingBy: 1)
            let offset = (Double(tick) * 0.37).truncatingRemainder(dividingBy: 1)
            return 0.2 + 0.8 * (0.5 - 0.5 * cos(2 * .pi * (seconds / period + offset)))
        case .listening:
            guard CallMeter.centre.contains(tick) else { return CallMeter.dim }
            return 0.3 + 0.7 * (0.5 - 0.5 * cos(2 * .pi * seconds / 1.6))
        case .thinking:
            let head = (seconds / 1.8).truncatingRemainder(dividingBy: 1) * Double(CallMeter.ticks + 3) - 1.5
            return abs(Double(tick) - head) <= 1.5 ? 1 : CallMeter.dim
        case .still:
            return CallMeter.dim
        }
    }

    private func still(_ tick: Int) -> Double {
        switch motion {
        case .talking: tick < 15 ? 1 : CallMeter.dim
        case .listening: CallMeter.centre.contains(tick) ? 1 : CallMeter.dim
        case .thinking: [4, 12, 20].contains(tick) ? 1 : CallMeter.dim
        case .ringing, .still: CallMeter.dim
        }
    }

    private static let ticks = 24
    private static let gap: CGFloat = 3
    private static let dim = 0.16
    private static let centre = 9...14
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
