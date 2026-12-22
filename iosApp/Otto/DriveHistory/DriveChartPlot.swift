import SwiftUI

struct DriveChartPlot: View {
    let chart: DriveHistoryShown.Chart

    private static let height: CGFloat = 180
    private static let lineWidth: CGFloat = 2.5
    private static let markWidth: CGFloat = 2
    private static let markDot: CGFloat = 8

    var body: some View {
        VStack(spacing: OttoSpace.near) {
            Canvas { context, size in
                draw(in: &context, size: size)
            }
            .frame(height: DriveChartPlot.height)
            HStack(spacing: 0) {
                ForEach(Array(chart.ticks.enumerated()), id: \.offset) { index, tick in
                    if index > 0 {
                        Spacer(minLength: OttoSpace.near)
                    }
                    OttoText(DriveWords.clock(tick), .small, color: OttoColors.muted)
                        .oneLine()
                }
            }
        }
        .accessibilityHidden(true)
    }

    private func draw(in context: inout GraphicsContext, size: CGSize) {
        let dot = DriveChartPlot.markDot
        let top = dot * 2
        let plot = size.height - top
        for mark in chart.marks {
            let x = mark * size.width
            var rule = Path()
            rule.move(to: CGPoint(x: x, y: dot))
            rule.addLine(to: CGPoint(x: x, y: size.height))
            context.stroke(rule, with: .color(OttoColors.fault), lineWidth: DriveChartPlot.markWidth)
            context.fill(Path(ellipseIn: CGRect(x: x - dot, y: 0, width: dot * 2, height: dot * 2)), with: .color(OttoColors.warning))
        }
        for line in chart.lines {
            let points = line.map { CGPoint(x: $0.x * size.width, y: top + (1 - $0.y) * plot) }
            draw(points, in: &context)
        }
    }

    private func draw(_ points: [CGPoint], in context: inout GraphicsContext) {
        guard let first = points.first else { return }
        let width = DriveChartPlot.lineWidth
        if points.count == 1 {
            context.fill(Path(ellipseIn: CGRect(x: first.x - width, y: first.y - width, width: width * 2, height: width * 2)), with: .color(OttoColors.ink))
            return
        }
        var path = Path()
        path.addLines(points)
        context.stroke(path, with: .color(OttoColors.ink), style: StrokeStyle(lineWidth: width, lineCap: .round, lineJoin: .round))
    }
}
