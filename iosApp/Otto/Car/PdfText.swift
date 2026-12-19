import CoreText
import SwiftUI
import UIKit

enum PdfText {
    static func font(_ type: OttoType, size: CGFloat) -> UIFont {
        guard let font = UIFont(name: type.font, size: size) else {
            preconditionFailure("no bundled font \(type.font)")
        }
        let tabular = [[UIFontDescriptor.FeatureKey.type: kNumberSpacingType, UIFontDescriptor.FeatureKey.selector: kMonospacedNumbersSelector]]
        return UIFont(descriptor: font.fontDescriptor.addingAttributes([.featureSettings: tabular]), size: size)
    }

    static func words(_ text: String, _ font: UIFont, _ color: Color, align: NSTextAlignment = .natural) -> NSAttributedString {
        let paragraph = NSMutableParagraphStyle()
        paragraph.alignment = align
        return NSAttributedString(string: text, attributes: [.font: font, .foregroundColor: UIColor(color), .paragraphStyle: paragraph])
    }

    static func height(_ text: NSAttributedString, width: CGFloat) -> CGFloat {
        ceil(text.boundingRect(with: CGSize(width: width, height: .greatestFiniteMagnitude), options: drawing, context: nil).height)
    }

    static func draw(_ text: NSAttributedString, x: CGFloat, top: CGFloat, width: CGFloat) {
        text.draw(with: CGRect(x: x, y: top, width: width, height: height(text, width: width)), options: drawing, context: nil)
    }

    static func rule(x: CGFloat, top: CGFloat, width: CGFloat, thick: CGFloat, color: Color) {
        UIColor(color).setFill()
        UIRectFill(CGRect(x: x, y: top, width: width, height: thick))
    }

    private static let drawing: NSStringDrawingOptions = [.usesLineFragmentOrigin, .usesFontLeading]
}

struct PdfStack {
    let lines: [NSAttributedString]
    let gap: CGFloat
    let width: CGFloat

    var height: CGFloat {
        lines.map { PdfText.height($0, width: width) }.reduce(0, +) + gap * CGFloat(max(lines.count - 1, 0))
    }

    func draw(x: CGFloat, top: CGFloat) {
        var y = top
        for line in lines {
            PdfText.draw(line, x: x, top: y, width: width)
            y += PdfText.height(line, width: width) + gap
        }
    }
}
