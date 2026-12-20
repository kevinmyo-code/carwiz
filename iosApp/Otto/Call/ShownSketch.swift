import CoreGraphics
import OttoShared

enum ShownTone: Equatable {
    case ink
    case muted
    case sunk
    case off
}

enum ShownMark: Equatable {
    case stroke([CGPoint], width: Double, tone: ShownTone)
    case slab(from: CGPoint, to: CGPoint, corner: Double, tone: ShownTone)
    case dot(center: CGPoint, radius: Double, tone: ShownTone)
    case pin(center: CGPoint, radius: Double, number: Int)
}

struct ShownSketch: Equatable {
    let height: Double
    let marks: [ShownMark]
}

struct ShownStep: Equatable {
    let sketch: ShownSketch
    let title: String
    let detail: String
    let done: Bool
}

struct ShownSpot: Equatable {
    let name: String
    let check: String
}

extension ShownSketch {
    init(_ sketch: Sketch) {
        height = sketch.height
        marks = sketch.marks.map(ShownSketch.mark)
    }

    private static func mark(_ mark: SketchMark) -> ShownMark {
        if let stroke = mark as? SketchMarkStroke {
            return .stroke(stroke.points.map(point), width: stroke.width, tone: tone(stroke.tone))
        }
        if let slab = mark as? SketchMarkSlab {
            return .slab(from: point(slab.from), to: point(slab.to), corner: slab.corner, tone: tone(slab.tone))
        }
        if let dot = mark as? SketchMarkDot {
            return .dot(center: point(dot.center), radius: dot.radius, tone: tone(dot.tone))
        }
        let pin = mark as! SketchMarkPin
        return .pin(center: point(pin.center), radius: pin.radius, number: Int(pin.number))
    }

    private static func point(_ point: SketchPoint) -> CGPoint {
        CGPoint(x: point.x, y: point.y)
    }

    private static func tone(_ tone: SketchTone) -> ShownTone {
        switch tone {
        case SketchTone.ink: .ink
        case SketchTone.muted: .muted
        case SketchTone.sunk: .sunk
        default: .off
        }
    }
}

extension ShownStep {
    init(_ step: StepLook) {
        self.init(sketch: ShownSketch(step.sketch), title: step.title, detail: step.detail, done: step.done)
    }
}

extension ShownSpot {
    init(_ spot: LeakSpot) {
        self.init(name: spot.name, check: spot.check)
    }
}
