import SwiftUI
import UIKit

enum PdfPage {
    static let paper = CGRect(x: 0, y: 0, width: 612, height: 792)
    static let margin: CGFloat = 54
    static let width = paper.width - margin * 2
    static let bottom = paper.height - margin
    static let headGap: CGFloat = 18

    static func write(_ pages: [() -> Void], title: String, to url: URL) throws {
        let renderer = UIGraphicsPDFRenderer(bounds: paper, format: format(title))
        try renderer.writePDF(to: url) { context in
            for (index, draw) in pages.enumerated() {
                context.beginPage()
                UIColor(OttoColors.paper).setFill()
                UIRectFill(paper)
                draw()
                footer(page: index + 1, of: pages.count)
            }
        }
    }

    private static func format(_ title: String) -> UIGraphicsPDFRendererFormat {
        let format = UIGraphicsPDFRendererFormat()
        format.documentInfo = [
            kCGPDFContextTitle as String: title,
            kCGPDFContextCreator as String: Words.appName,
        ]
        return format
    }

    private static func footer(page: Int, of pages: Int) {
        let words = PdfText.words(Words.sharePdfFoot(page, pages), PdfText.font(.small, size: 8), OttoColors.paperMuted, align: .center)
        PdfText.draw(words, x: margin, top: bottom + footerGap, width: width)
    }

    private static let footerGap: CGFloat = 16
}
