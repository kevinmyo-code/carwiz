import SwiftUI

struct LiveTrace: View {
    let trace: [LiveShown.TracePoint]
    let height: CGFloat
    let stroke: CGFloat
    let windowMinutes: Int
    var grid = false
    @Environment(\.loops) private var loops
    @State private var glide: TraceGlide

    init(trace: [LiveShown.TracePoint], height: CGFloat, stroke: CGFloat, windowMinutes: Int, grid: Bool = false) {
        self.trace = trace
        self.height = height
        self.stroke = stroke
        self.windowMinutes = windowMinutes
        self.grid = grid
        _glide = State(initialValue: TraceGlide(resting: trace, at: Date()))
    }

    var body: some View {
        MotionClock(restsAt: glide.restsAt) { now in
            drawing(loops ? glide.points(at: now) : trace)
        }
        .frame(maxWidth: .infinity)
        .frame(height: height)
        .onChange(of: trace) { glide = glide.changed(to: trace, at: Date(), windowSeconds: Double(windowMinutes) * 60) }
        .accessibilityHidden(true)
    }

    private func drawing(_ points: [LiveShown.TracePoint]) -> some View {
        Canvas { context, size in
            if grid {
                context.stroke(gridRules(size), with: .color(OttoColors.quiet), lineWidth: OttoStroke.rule)
            }
            context.stroke(line(points, size), with: .color(OttoColors.ink), style: StrokeStyle(lineWidth: stroke, lineCap: .round, lineJoin: .round))
        }
    }

    private func gridRules(_ size: CGSize) -> Path {
        var path = Path()
        for index in 0..<LiveTrace.gridRules {
            let y = OttoStroke.rule / 2 + (size.height - OttoStroke.rule) * CGFloat(index) / CGFloat(LiveTrace.gridRules - 1)
            path.move(to: CGPoint(x: 0, y: y))
            path.addLine(to: CGPoint(x: size.width, y: y))
        }
        return path
    }

    private func line(_ points: [LiveShown.TracePoint], _ size: CGSize) -> Path {
        var path = Path()
        var drawing = false
        for point in points {
            guard let y = point.y else {
                drawing = false
                continue
            }
            let at = CGPoint(x: stroke + CGFloat(point.x) * (size.width - 2 * stroke), y: size.height - stroke - CGFloat(y) * (size.height - 2 * stroke))
            if !drawing {
                path.move(to: at)
            }
            path.addLine(to: at)
            drawing = true
        }
        return path
    }

    private static let gridRules = 3
}
