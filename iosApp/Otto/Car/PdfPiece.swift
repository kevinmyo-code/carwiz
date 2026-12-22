import UIKit

struct PdfPiece {
    var above: CGFloat = 0
    let height: CGFloat
    let draw: (CGFloat) -> Void

    static func stacked(_ pieces: [PdfPiece], above: CGFloat) -> PdfPiece {
        PdfPiece(above: above, height: pieces.map { $0.above + $0.height }.reduce(0, +)) { top in
            var y = top
            for piece in pieces {
                y += piece.above
                piece.draw(y)
                y += piece.height
            }
        }
    }
}

struct PdfPages {
    private struct Placed {
        let piece: PdfPiece
        let top: CGFloat
    }

    private var pages: [[Placed]] = [[]]
    private var bottom = PdfPage.margin

    var drawings: [() -> Void] {
        pages.map { page in
            return { page.forEach { $0.piece.draw($0.top) } }
        }
    }

    mutating func add(_ piece: PdfPiece, repeating head: PdfPiece? = nil) {
        if bottom + piece.above + piece.height > PdfPage.bottom, pages.last?.isEmpty == false {
            pages.append([])
            bottom = PdfPage.margin
            if let head {
                place(head, at: bottom)
            }
            place(piece, at: bottom)
        } else {
            place(piece, at: bottom + piece.above)
        }
    }

    private mutating func place(_ piece: PdfPiece, at top: CGFloat) {
        pages[pages.count - 1].append(Placed(piece: piece, top: top))
        bottom = top + piece.height
    }
}
