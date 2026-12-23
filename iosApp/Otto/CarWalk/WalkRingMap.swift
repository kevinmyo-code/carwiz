import SwiftUI

struct WalkRingMap: View {
    let filled: Set<Int>
    let slots: Int
    @ObservedObject var place: WalkPlace

    var body: some View {
        Canvas { canvas, size in
            let radius = min(size.width, size.height) / 2 - WalkRingMap.you - WalkRingMap.yourEdge
            let center = CGPoint(x: size.width / 2, y: size.height / 2)
            let step = 360 / Double(slots)
            for slot in 0..<slots {
                let middle = WalkRingMap.frontIsAtTheBottom + Double(slot) * step
                let half = step * WalkRingMap.slotShare / 2
                let arc = Path { $0.addArc(center: center, radius: radius, startAngle: .degrees(middle - half), endAngle: .degrees(middle + half), clockwise: false) }
                canvas.stroke(arc, with: .color(filled.contains(slot) ? OttoColors.ink : OttoColors.segmentOff), lineWidth: WalkRingMap.ring)
            }
            drawCar(canvas, around: center, in: size)
            if let bearing = place.bearing {
                let angle = bearing * .pi / 180
                let spot = CGPoint(x: center.x - sin(angle) * radius, y: center.y + cos(angle) * radius)
                canvas.fill(dot(at: spot, WalkRingMap.you + WalkRingMap.yourEdge), with: .color(OttoColors.card))
                canvas.fill(dot(at: spot, WalkRingMap.you), with: .color(OttoColors.ink))
            }
        }
        .frame(width: WalkRingMap.size, height: WalkRingMap.size)
        .accessibilityElement()
        .accessibilityLabel(Words.walkMap(filled.count, slots))
    }

    private func dot(at spot: CGPoint, _ radius: CGFloat) -> Path {
        Path(ellipseIn: CGRect(x: spot.x - radius, y: spot.y - radius, width: radius * 2, height: radius * 2))
    }

    private func drawCar(_ canvas: GraphicsContext, around center: CGPoint, in size: CGSize) {
        let car = CGSize(width: size.width * WalkRingMap.carWidth, height: size.height * WalkRingMap.carLength)
        let body = CGRect(x: center.x - car.width / 2, y: center.y - car.height / 2, width: car.width, height: car.height)
        canvas.fill(Path(roundedRect: body, cornerRadius: car.width / 3), with: .color(OttoColors.muted))
        let glass = CGSize(width: car.width * WalkRingMap.slotShare, height: car.height * WalkRingMap.glassLength)
        let top = body.minY + car.height * (1 - WalkRingMap.glassFromNose) - glass.height
        canvas.fill(Path(roundedRect: CGRect(x: center.x - glass.width / 2, y: top, width: glass.width, height: glass.height), cornerRadius: glass.height / 3), with: .color(OttoColors.card))
    }

    private static let size: CGFloat = 116
    private static let ring: CGFloat = 8
    private static let you: CGFloat = 9
    private static let yourEdge: CGFloat = 3
    private static let frontIsAtTheBottom = 90.0
    private static let slotShare = 0.62
    private static let carWidth = 0.26
    private static let carLength = 0.52
    private static let glassFromNose = 0.3
    private static let glassLength = 0.14
}
