import SwiftUI

struct FrameTrendBlock: View {
    let trend: CodeFrame.Trend

    private static let height: CGFloat = 120
    private static let edge: CGFloat = 4
    private static let lineWidth: CGFloat = 2.5
    private static let markWidth: CGFloat = 2

    var body: some View {
        Block(head: FreezeFrameWords.trendHead(trend)) {
            Canvas { context, size in
                draw(in: &context, size: size)
            }
            .frame(height: FrameTrendBlock.height)
            .accessibilityHidden(true)
            TrendLabels(codeSet: trend.codeSet) {
                OttoText(DriveWords.monthAndDay(trend.from), .small, color: OttoColors.muted)
                OttoText(FreezeFrameWords.today, .small, color: OttoColors.muted)
                if trend.codeSet != nil {
                    OttoText(DriveWords.codeSetLegend, .label, color: OttoColors.fault)
                }
            }
            .clipped()
        }
    }

    private func draw(in context: inout GraphicsContext, size: CGSize) {
        if let codeSet = trend.codeSet {
            var rule = Path()
            rule.move(to: CGPoint(x: codeSet * size.width, y: 0))
            rule.addLine(to: CGPoint(x: codeSet * size.width, y: size.height))
            context.stroke(rule, with: .color(OttoColors.fault), lineWidth: FrameTrendBlock.markWidth)
        }
        let edge = FrameTrendBlock.edge
        var line = Path()
        line.addLines(trend.line.map { CGPoint(x: $0.x * size.width, y: edge + (1 - $0.y) * (size.height - 2 * edge)) })
        context.stroke(line, with: .color(OttoColors.ink), style: StrokeStyle(lineWidth: FrameTrendBlock.lineWidth, lineCap: .round, lineJoin: .round))
    }
}

private struct TrendLabels: Layout {
    let codeSet: Double?

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        CGSize(width: proposal.width ?? 0, height: subviews.map { $0.sizeThatFits(.unspecified).height }.max() ?? 0)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        let sizes = subviews.map { $0.sizeThatFits(.unspecified) }
        let gap = OttoSpace.near
        let markLeft = codeSet.map { min(max($0 * bounds.width - sizes[2].width / 2, 0), bounds.width - sizes[2].width) }
        let startFits = markLeft.map { $0 >= sizes[0].width + gap } ?? true
        let todayFits = markLeft.map { $0 + sizes[2].width + gap <= bounds.width - sizes[1].width } ?? true
        let hidden = CGPoint(x: bounds.maxX + bounds.width, y: bounds.minY)
        subviews[0].place(at: startFits ? CGPoint(x: bounds.minX, y: bounds.minY) : hidden, proposal: .unspecified)
        subviews[1].place(at: todayFits ? CGPoint(x: bounds.maxX - sizes[1].width, y: bounds.minY) : hidden, proposal: .unspecified)
        if let markLeft {
            subviews[2].place(at: CGPoint(x: bounds.minX + markLeft, y: bounds.minY), proposal: .unspecified)
        }
    }
}
