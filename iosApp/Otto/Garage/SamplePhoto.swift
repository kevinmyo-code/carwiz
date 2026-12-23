import UIKit

enum SamplePhoto {
    static let car: CarPhoto? = {
        let file = FileManager.default.temporaryDirectory.appendingPathComponent("sample-car.jpg")
        guard let jpeg = drawing.jpegData(compressionQuality: 0.9), (try? jpeg.write(to: file)) != nil else { return nil }
        return CarPhoto(path: file.path, edit: 0)
    }()

    private static let size = CGSize(width: 1200, height: 800)

    private static var drawing: UIImage {
        UIGraphicsImageRenderer(size: size).image { canvas in
            fill(canvas, .systemTeal, CGRect(origin: .zero, size: size))
            fill(canvas, .darkGray, CGRect(x: 0, y: 540, width: size.width, height: 260))
            UIColor.systemRed.setFill()
            UIBezierPath(roundedRect: CGRect(x: 180, y: 390, width: 840, height: 160), cornerRadius: 60).fill()
            cabin.fill()
            UIColor.black.setFill()
            for left in [290, 750] {
                UIBezierPath(ovalIn: CGRect(x: left, y: 470, width: 160, height: 160)).fill()
            }
        }
    }

    private static var cabin: UIBezierPath {
        let path = UIBezierPath()
        path.move(to: CGPoint(x: 340, y: 400))
        path.addLine(to: CGPoint(x: 460, y: 270))
        path.addLine(to: CGPoint(x: 740, y: 270))
        path.addLine(to: CGPoint(x: 880, y: 400))
        path.close()
        return path
    }

    private static func fill(_ canvas: UIGraphicsImageRendererContext, _ color: UIColor, _ area: CGRect) {
        color.setFill()
        canvas.fill(area)
    }
}
