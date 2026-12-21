import SwiftUI

struct SketchCanvas: View {
    let sketch: ShownSketch
    var said: String?

    var body: some View {
        Canvas { context, size in
            for mark in sketch.marks {
                SketchCanvas.paint(mark, in: &context, unit: size.width)
            }
        }
        .aspectRatio(1 / sketch.height, contentMode: .fit)
        .accessibilityHidden(said == nil)
        .accessibilityLabel(said ?? "")
    }

    private static func paint(_ mark: ShownMark, in context: inout GraphicsContext, unit: CGFloat) {
        switch mark {
        case let .stroke(points, width, tone):
            var path = Path()
            path.addLines(points.map { scaled($0, unit) })
            context.stroke(path, with: .color(color(tone)), style: StrokeStyle(lineWidth: width * unit, lineCap: .round, lineJoin: .round))
        case let .slab(from, to, corner, tone):
            let box = CGRect(origin: scaled(from, unit), size: CGSize(width: (to.x - from.x) * unit, height: (to.y - from.y) * unit))
            context.fill(Path(roundedRect: box, cornerRadius: corner * unit), with: .color(color(tone)))
        case let .dot(center, radius, tone):
            context.fill(disc(scaled(center, unit), radius * unit), with: .color(color(tone)))
        case let .fill(points, tone):
            var path = Path()
            path.addLines(points.map { scaled($0, unit) })
            path.closeSubpath()
            context.fill(path, with: .color(color(tone)))
        case let .label(text, center, size, tone):
            let words = Text(text).font(.custom(OttoType.heading.font, fixedSize: size * unit)).foregroundStyle(color(tone))
            context.draw(words, at: scaled(center, unit), anchor: .center)
        case let .pin(center, radius, number):
            let middle = scaled(center, unit)
            context.fill(disc(middle, radius * unit), with: .color(OttoColors.ink))
            let numeral = Text("\(number)").font(.custom(OttoType.code.font, fixedSize: radius * unit * numberShare)).foregroundStyle(OttoColors.card)
            context.draw(numeral, at: middle, anchor: .center)
        }
    }

    private static func scaled(_ point: CGPoint, _ unit: CGFloat) -> CGPoint {
        CGPoint(x: point.x * unit, y: point.y * unit)
    }

    private static func disc(_ center: CGPoint, _ radius: CGFloat) -> Path {
        Path(ellipseIn: CGRect(x: center.x - radius, y: center.y - radius, width: radius * 2, height: radius * 2))
    }

    private static func color(_ tone: ShownTone) -> Color {
        switch tone {
        case .ink: OttoColors.ink
        case .muted: OttoColors.muted
        case .sunk: OttoColors.sunk
        case .off: OttoColors.segmentOff
        case .mid: OttoColors.sketchEdge
        case .card: OttoColors.card
        case .fault: OttoColors.warning
        case .onFault: OttoColors.onWarning
        }
    }

    private static let numberShare: CGFloat = 1.2
}
