import SwiftUI

struct Tick: Shape {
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
