import SwiftUI

private enum LaneSize {
    static let lane: CGFloat = 20
    static let baseLine: CGFloat = 2
    static let mark: CGFloat = 14
    static let ring: CGFloat = 3
    static let scanRow: CGFloat = 10
    static let scanDot: CGFloat = 6
    static let keyBar = CGSize(width: 18, height: 10)
    static let keyRing = CGSize(width: 12, height: 12)
}

struct CodeLaneRow: View {
    let lane: HealthHistoryShown.Lane
    let window: HealthHistoryShown.Window
    let showsMeaning: Bool

    var body: some View {
        LaneRow(name: lane.code, type: .code, end: HealthHistoryWords.end(lane.end, in: window), line: showsMeaning ? lane.meaning : nil, spoken: HealthHistoryWords.spoken(lane, in: window)) {
            LaneBar(bars: pendingFirst, repairs: lane.repairs)
        }
    }

    private var pendingFirst: [LaneBar.Bar] {
        let bars = lane.spans.map { LaneBar.Bar(span: $0.span, mark: $0.mark) }
        return bars.filter { $0.mark == .pending } + bars.filter { $0.mark != .pending }
    }
}

struct EngineLightRow: View {
    let spans: [HealthHistoryShown.Span]
    let onNow: Bool
    let window: HealthHistoryShown.Window

    var body: some View {
        LaneRow(name: Words.healthLight, type: .strong, end: onNow ? Words.healthOnNow : Words.healthLightOn(spans.count), spoken: HealthHistoryWords.spoken(light: spans, in: window)) {
            LaneBar(bars: spans.map { LaneBar.Bar(span: $0, mark: .stored) }, repairs: [])
        }
    }
}

struct ScansRow: View {
    let scans: [Double]

    var body: some View {
        LaneRow(name: Words.healthScans, type: .strong, end: "\(scans.count)", spoken: Words.healthSpokenScans(scans.count)) {
            Canvas { context, size in
                let dot = LaneSize.scanDot
                for scan in scans {
                    let left: CGFloat = min(max(scan * size.width - dot / 2, 0), size.width - dot)
                    context.fill(Path(ellipseIn: CGRect(x: left, y: (size.height - dot) / 2, width: dot, height: dot)), with: .color(OttoColors.ink))
                }
            }
            .frame(height: LaneSize.scanRow)
        }
    }
}

private struct LaneRow<Lane: View>: View {
    let name: String
    let type: OttoType
    let end: String
    var line: String?
    let spoken: String
    @ViewBuilder let lane: Lane

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.tight) {
            ViewThatFits(in: .horizontal) {
                HStack(spacing: OttoSpace.row) {
                    OttoText(name, type)
                    Spacer(minLength: 0)
                    OttoText(end, .small, color: OttoColors.muted)
                }
                VStack(alignment: .leading, spacing: 0) {
                    OttoText(name, type)
                    OttoText(end, .small, color: OttoColors.muted)
                }
            }
            if let line {
                OttoText(line, .small, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
            }
            lane
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(spoken)
    }
}

private struct LaneBar: View {
    struct Bar {
        let span: HealthHistoryShown.Span
        let mark: HealthHistoryShown.Mark
    }

    let bars: [Bar]
    let repairs: [HealthHistoryShown.RepairMark]

    var body: some View {
        Canvas { context, size in
            let base = CGRect(x: 0, y: (size.height - LaneSize.baseLine) / 2, width: size.width, height: LaneSize.baseLine)
            context.fill(Path(base), with: .color(OttoColors.segmentOff))
            for bar in bars {
                draw(bar, in: &context, size: size)
            }
            for repair in repairs {
                draw(repair, in: &context, size: size)
            }
        }
        .frame(height: LaneSize.lane)
    }

    private func draw(_ bar: Bar, in context: inout GraphicsContext, size: CGSize) {
        let left: CGFloat = bar.span.start * size.width
        let right: CGFloat = bar.span.end * size.width
        let width = max(right - left, LaneSize.mark)
        let start = min(max((left + right - width) / 2, 0), size.width - width)
        let shape = CGRect(x: start, y: (size.height - LaneSize.mark) / 2, width: width, height: LaneSize.mark)
        context.fill(Path(roundedRect: shape, cornerRadius: LaneSize.mark / 2), with: .color(bar.mark.color))
    }

    private func draw(_ repair: HealthHistoryShown.RepairMark, in context: inout GraphicsContext, size: CGSize) {
        let left: CGFloat = min(repair.at * size.width, size.width - LaneSize.mark)
        let shape = CGRect(x: left, y: (size.height - LaneSize.mark) / 2, width: LaneSize.mark, height: LaneSize.mark)
        context.fill(Path(ellipseIn: shape), with: .color(OttoColors.card))
        context.stroke(Path(ellipseIn: shape.insetBy(dx: LaneSize.ring / 2, dy: LaneSize.ring / 2)), with: .color(HealthHistoryShown.Mark.repair.color), lineWidth: LaneSize.ring)
    }
}

struct TickRow: View {
    let ticks: HealthHistoryShown.Ticks

    var body: some View {
        TickLabels(at: ticks.all.map(\.at), areDays: ticks.areDays) {
            ForEach(Array(ticks.all.enumerated()), id: \.offset) { _, tick in
                OttoText(HealthHistoryWords.tick(tick, areDays: ticks.areDays), .small, color: OttoColors.muted)
            }
        }
        .clipped()
        .accessibilityHidden(true)
    }
}

private struct TickLabels: Layout {
    let at: [Double]
    let areDays: Bool

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        CGSize(width: proposal.width ?? 0, height: subviews.map { $0.sizeThatFits(.unspecified).height }.max() ?? 0)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        let spans = zip(at, subviews).map { tick, label -> ClosedRange<CGFloat> in
            let width = label.sizeThatFits(.unspecified).width
            let left: CGFloat = tick * (areDays ? bounds.width - width : bounds.width)
            let start: CGFloat = max(min(left, bounds.width - width), 0)
            return start ... start + width
        }
        var shown: [Int] = []
        for index in inOrderOfNeed where shown.allSatisfy({ isClear(spans[index], of: spans[$0]) }) {
            shown.append(index)
        }
        let hidden = CGPoint(x: bounds.maxX + bounds.width, y: bounds.minY)
        for index in subviews.indices {
            let place = shown.contains(index) ? CGPoint(x: bounds.minX + spans[index].lowerBound, y: bounds.minY) : hidden
            subviews[index].place(at: place, proposal: .unspecified)
        }
    }

    private var inOrderOfNeed: [Int] {
        guard areDays, let last = at.indices.last, last > 0 else { return Array(at.indices) }
        return [0, last] + Array(1 ..< last)
    }

    private func isClear(_ span: ClosedRange<CGFloat>, of other: ClosedRange<CGFloat>) -> Bool {
        span.lowerBound >= other.upperBound + OttoSpace.near || other.lowerBound >= span.upperBound + OttoSpace.near
    }
}

struct MarkLegend: View {
    let marks: [HealthHistoryShown.Mark]

    var body: some View {
        ChipFlow(spacing: OttoSpace.gutter) {
            ForEach(marks, id: \.self) { mark in
                HStack(spacing: OttoSpace.near) {
                    MarkKey(mark: mark)
                    OttoText(HealthHistoryWords.mark(mark), .small, color: OttoColors.muted)
                }
                .accessibilityElement(children: .combine)
            }
        }
    }
}

private struct MarkKey: View {
    let mark: HealthHistoryShown.Mark

    var body: some View {
        switch mark {
        case .repair:
            Circle()
                .strokeBorder(mark.color, lineWidth: LaneSize.ring)
                .frame(width: LaneSize.keyRing.width, height: LaneSize.keyRing.height)
        case .stored, .pending:
            Capsule()
                .fill(mark.color)
                .frame(width: LaneSize.keyBar.width, height: LaneSize.keyBar.height)
        }
    }
}

private extension HealthHistoryShown.Mark {
    var color: Color {
        switch self {
        case .stored: OttoColors.warning
        case .pending: OttoColors.line
        case .repair: OttoColors.ink
        }
    }
}
