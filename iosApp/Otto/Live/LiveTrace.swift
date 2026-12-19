import SwiftUI

struct LiveTrace: View {
    let trace: [LiveShown.TracePoint]
    let height: CGFloat
    let stroke: CGFloat
    var grid = false

    var body: some View {
        Canvas { context, size in
            if grid {
                context.stroke(gridRules(size), with: .color(OttoColors.quiet), lineWidth: OttoStroke.rule)
            }
            context.stroke(line(size), with: .color(OttoColors.ink), style: StrokeStyle(lineWidth: stroke, lineCap: .round, lineJoin: .round))
        }
        .frame(maxWidth: .infinity)
        .frame(height: height)
        .accessibilityHidden(true)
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

    private func line(_ size: CGSize) -> Path {
        var path = Path()
        var drawing = false
        for point in trace {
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
