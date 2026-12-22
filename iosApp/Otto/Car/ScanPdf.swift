import SwiftUI
import UIKit

struct ScanPdf {
    let printed: PrintedScan

    func write(to url: URL) throws {
        let pieces = [head] + printed.sections.flatMap(ScanPdfRows.pieces)
        let drawings: [() -> Void] = ScanPdf.pages(of: pieces).map { page in
            return { ScanPdf.draw(page) }
        }
        try PdfPage.write(drawings, title: "\(printed.label), \(printed.model)", to: url)
    }

    private var head: PdfPiece {
        let small = PdfText.font(.body, size: 10)
        let stack = PdfStack(
            lines: [
                PdfText.words(printed.label, PdfText.font(.label, size: 10), OttoColors.paperMuted),
                PdfText.words(printed.model, PdfText.font(.title, size: 22), OttoColors.onPaper),
            ] + (printed.facts + [printed.source]).map { PdfText.words($0, small, OttoColors.paperMuted) },
            gap: 4,
            width: PdfPage.width
        )
        return PdfPiece(height: stack.height) { stack.draw(x: PdfPage.margin, top: $0) }
    }

    private struct Placed {
        let piece: PdfPiece
        let top: CGFloat
    }

    private static func pages(of pieces: [PdfPiece]) -> [[Placed]] {
        var pages: [[Placed]] = []
        var bottom = PdfPage.margin
        for piece in pieces {
            var top = bottom + piece.above
            if pages.isEmpty || top + piece.height > PdfPage.bottom {
                pages.append([])
                top = PdfPage.margin
            }
            pages[pages.count - 1].append(Placed(piece: piece, top: top))
            bottom = top + piece.height
        }
        return pages
    }

    private static func draw(_ page: [Placed]) {
        for placed in page {
            placed.piece.draw(placed.top)
        }
    }
}
