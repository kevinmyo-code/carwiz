import SwiftUI
import UIKit

struct LogbookPdf {
    let model: String
    let logbook: SharedLogbook
    let symbol: String
    let shared: Date

    func write(to url: URL) throws {
        let columns = PdfColumns(left: LogbookPdf.margin, width: LogbookPdf.width, showsCost: logbook.table.showsCost)
        let head = self.head
        let columnHead = columns.head
        let rows = logbook.rows.map(columns.row)
        let room = LogbookPdf.bottom - LogbookPdf.margin - columnHead.height
        let pages = LogbookPdf.pages(of: rows, first: room - head.height - LogbookPdf.headGap, rest: room)
        let renderer = UIGraphicsPDFRenderer(bounds: LogbookPdf.paper, format: format)
        try renderer.writePDF(to: url) { context in
            for (index, page) in pages.enumerated() {
                context.beginPage()
                UIColor(OttoColors.paper).setFill()
                UIRectFill(LogbookPdf.paper)
                var top = LogbookPdf.margin
                if index == 0 {
                    head.draw(x: LogbookPdf.margin, top: top)
                    top += head.height + LogbookPdf.headGap
                }
                columnHead.draw(top: top)
                top += columnHead.height
                for row in page {
                    row.draw(top: top)
                    top += row.height
                }
                footer(page: index + 1, of: pages.count)
            }
        }
    }

    private var head: PdfStack {
        let small = PdfText.font(.body, size: 10)
        return PdfStack(
            lines: [
                PdfText.words(ShareLogbookWords.pageLabel, PdfText.font(.label, size: 10), OttoColors.paperMuted),
                PdfText.words(model, PdfText.font(.title, size: 22), OttoColors.onPaper),
                PdfText.words(ShareLogbookWords.vinLine(logbook.vin), small, OttoColors.paperMuted),
                PdfText.words(ShareLogbookWords.facts(logbook, symbol: symbol, shared: shared), small, OttoColors.paperMuted),
            ],
            gap: 4,
            width: LogbookPdf.width
        )
    }

    private var format: UIGraphicsPDFRendererFormat {
        let format = UIGraphicsPDFRendererFormat()
        format.documentInfo = [
            kCGPDFContextTitle as String: "\(ShareLogbookWords.pageLabel), \(model)",
            kCGPDFContextCreator as String: Words.appName,
        ]
        return format
    }

    private func footer(page: Int, of pages: Int) {
        let words = PdfText.words(ShareLogbookWords.footer(page: page, of: pages), PdfText.font(.small, size: 8), OttoColors.paperMuted, align: .center)
        PdfText.draw(words, x: LogbookPdf.margin, top: LogbookPdf.bottom + LogbookPdf.footerGap, width: LogbookPdf.width)
    }

    private static func pages(of rows: [PdfRow], first: CGFloat, rest: CGFloat) -> [[PdfRow]] {
        var pages: [[PdfRow]] = [[]]
        var room = first
        for row in rows {
            if row.height > room, !pages[pages.count - 1].isEmpty {
                pages.append([])
                room = rest
            }
            pages[pages.count - 1].append(row)
            room -= row.height
        }
        return pages
    }

    private static let paper = CGRect(x: 0, y: 0, width: 612, height: 792)
    private static let margin: CGFloat = 54
    private static let width = paper.width - margin * 2
    private static let bottom = paper.height - margin
    private static let headGap: CGFloat = 18
    private static let footerGap: CGFloat = 16
}
