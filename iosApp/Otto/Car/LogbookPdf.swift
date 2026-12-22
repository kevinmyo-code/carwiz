import SwiftUI
import UIKit

struct LogbookPdf {
    let model: String
    let logbook: SharedLogbook
    let symbol: String
    let shared: Date

    func write(to url: URL) throws {
        let columns = PdfColumns(left: PdfPage.margin, width: PdfPage.width, showsCost: logbook.table.showsCost)
        let head = self.head
        let columnHead = columns.head
        let rows = logbook.rows.map(columns.row)
        let room = PdfPage.bottom - PdfPage.margin - columnHead.height
        let pages = LogbookPdf.pages(of: rows, first: room - head.height - PdfPage.headGap, rest: room)
        let drawings: [() -> Void] = pages.enumerated().map { index, page in
            return { LogbookPdf.draw(page, head: index == 0 ? head : nil, columnHead: columnHead) }
        }
        try PdfPage.write(drawings, title: "\(ShareLogbookWords.pageLabel), \(model)", to: url)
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
            width: PdfPage.width
        )
    }

    private static func draw(_ rows: [PdfRow], head: PdfStack?, columnHead: PdfRow) {
        var top = PdfPage.margin
        if let head {
            head.draw(x: PdfPage.margin, top: top)
            top += head.height + PdfPage.headGap
        }
        for row in [columnHead] + rows {
            row.draw(top: top)
            top += row.height
        }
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
}
