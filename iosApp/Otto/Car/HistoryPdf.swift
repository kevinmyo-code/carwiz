import SwiftUI
import UIKit

struct HistoryPdf {
    let printed: PrintedHistory

    func write(to url: URL) throws {
        var pages = PdfPages()
        pages.add(head)
        printed.sections.flatMap(PdfSections.pieces).forEach { pages.add($0) }
        if let table = printed.table {
            add(table, to: &pages)
        }
        try PdfPage.write(pages.drawings, title: "\(printed.label), \(printed.model)", to: url)
    }

    private func add(_ table: PrintedHistory.Table, to pages: inout PdfPages) {
        let columns = PdfColumns(left: PdfPage.margin, width: PdfPage.width, showsCost: table.showsCost)
        let columnHead = columns.head.piece
        let rows = table.rows.map { columns.row($0).piece }
        let start = PdfSections.start(head: table.head, note: table.note) + [columnHead] + rows.prefix(1)
        pages.add(PdfPiece.stacked(start, above: PdfSections.gap))
        rows.dropFirst().forEach { pages.add($0, repeating: columnHead) }
    }

    private var head: PdfPiece {
        let body = PdfText.font(.body, size: 10)
        let small = PdfText.font(.small, size: 8.5)
        let stack = PdfStack(
            lines: [
                PdfText.words(printed.label, PdfText.font(.label, size: 10), OttoColors.paperMuted),
                PdfText.words(printed.model, PdfText.font(.title, size: 22), OttoColors.onPaper),
            ] + printed.facts.map { PdfText.words($0, body, OttoColors.onPaper) }
                + [printed.leftOut, printed.seal].compactMap { $0 }.map { PdfText.words($0, small, OttoColors.paperMuted) },
            gap: 4,
            width: PdfPage.width
        )
        return PdfPiece(height: stack.height) { stack.draw(x: PdfPage.margin, top: $0) }
    }
}
