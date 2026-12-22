import SwiftUI
import UIKit

enum PdfSections {
    static let gap: CGFloat = 14

    static func pieces(_ section: PrintedScan.Section) -> [PdfPiece] {
        let rows = paired(section.rows)
        return [PdfPiece.stacked(start(head: section.head, note: section.note) + rows.prefix(1), above: gap)] + rows.dropFirst()
    }

    static func start(head text: String, note under: String?) -> [PdfPiece] {
        [head(text)] + [under.map(note)].compactMap { $0 }
    }

    private static func paired(_ rows: [PrintedScan.Row]) -> [PdfPiece] {
        var pieces: [PdfPiece] = []
        var rest = rows[...]
        while let row = rest.popFirst() {
            switch row {
            case let .code(code, meaning, tag):
                pieces.append(self.code(code, meaning: meaning, tag: tag))
            case let .reading(left):
                let right = rest.first?.asReading
                if right != nil {
                    rest.removeFirst()
                }
                pieces.append(readings([left, right].compactMap { $0 }))
            case let .line(text):
                pieces.append(line(text))
            }
        }
        return pieces
    }

    private static func head(_ text: String) -> PdfPiece {
        let words = PdfText.words(text, PdfText.font(.strong, size: 12), OttoColors.onPaper)
        let ruleTop = PdfText.height(words, width: PdfPage.width) + pad
        return PdfPiece(height: ruleTop + headRule) { top in
            PdfText.draw(words, x: PdfPage.margin, top: top, width: PdfPage.width)
            PdfText.rule(x: PdfPage.margin, top: top + ruleTop, width: PdfPage.width, thick: headRule, color: OttoColors.onPaper)
        }
    }

    private static func note(_ text: String) -> PdfPiece {
        let words = PdfText.words(text, PdfText.font(.small, size: 8.5), OttoColors.paperMuted)
        return PdfPiece(above: pad, height: PdfText.height(words, width: PdfPage.width)) { top in
            PdfText.draw(words, x: PdfPage.margin, top: top, width: PdfPage.width)
        }
    }

    private static func line(_ text: String) -> PdfPiece {
        let words = PdfText.words(text, PdfText.font(.body, size: 10), OttoColors.onPaper)
        return PdfPiece(height: PdfText.height(words, width: PdfPage.width) + pad * 2) { top in
            PdfText.draw(words, x: PdfPage.margin, top: top + pad, width: PdfPage.width)
        }
    }

    private static func code(_ code: String, meaning: String, tag: String?) -> PdfPiece {
        let codeWords = PdfText.words(code, PdfText.font(.code, size: 11), OttoColors.onPaper)
        let tagWords = PdfText.words(tag ?? "", PdfText.font(.label, size: 9), OttoColors.paperMuted, align: .right)
        let meaningWords = PdfText.words(meaning, PdfText.font(.body, size: 10), OttoColors.onPaper)
        let codeWidth = PdfPage.width - tagWidth - columnGap
        let first = max(PdfText.height(codeWords, width: codeWidth), PdfText.height(tagWords, width: tagWidth))
        let ruleTop = pad + first + underGap + PdfText.height(meaningWords, width: PdfPage.width) + pad
        return PdfPiece(height: ruleTop + rowRule) { top in
            PdfText.draw(codeWords, x: PdfPage.margin, top: top + pad, width: codeWidth)
            PdfText.draw(tagWords, x: PdfPage.margin + codeWidth + columnGap, top: top + pad, width: tagWidth)
            PdfText.draw(meaningWords, x: PdfPage.margin, top: top + pad + first + underGap, width: PdfPage.width)
            PdfText.rule(x: PdfPage.margin, top: top + ruleTop, width: PdfPage.width, thick: rowRule, color: OttoColors.paperRule)
        }
    }

    private static func readings(_ pair: [PrintedScan.Reading]) -> PdfPiece {
        let cells = pair.map(cell)
        let ruleTop = pad * 2 + (cells.map(\.height).max() ?? 0)
        return PdfPiece(height: ruleTop + rowRule) { top in
            for (index, cell) in cells.enumerated() {
                let x = PdfPage.margin + CGFloat(index) * (cellWidth + cellGap)
                PdfText.draw(cell.name, x: x, top: top + pad, width: nameWidth)
                PdfText.draw(cell.value, x: x + nameWidth + columnGap, top: top + pad, width: valueWidth)
                PdfText.rule(x: x, top: top + ruleTop, width: cellWidth, thick: rowRule, color: OttoColors.paperRule)
            }
        }
    }

    private struct Cell {
        let name: NSAttributedString
        let value: NSAttributedString

        var height: CGFloat {
            max(PdfText.height(name, width: PdfSections.nameWidth), PdfText.height(value, width: PdfSections.valueWidth))
        }
    }

    private static func cell(_ reading: PrintedScan.Reading) -> Cell {
        Cell(
            name: PdfText.words(reading.name, PdfText.font(.body, size: 10), OttoColors.paperMuted),
            value: PdfText.words(reading.value, PdfText.font(.strong, size: 10), OttoColors.onPaper, align: .right)
        )
    }

    private static let pad: CGFloat = 3
    private static let columnGap: CGFloat = 12
    private static let underGap: CGFloat = 2
    private static let headRule: CGFloat = 1
    private static let rowRule: CGFloat = 0.5
    private static let tagWidth: CGFloat = 170
    private static let cellGap: CGFloat = 24
    private static let cellWidth = (PdfPage.width - cellGap) / 2
    private static let valueWidth: CGFloat = 80
    private static let nameWidth = cellWidth - columnGap - valueWidth
}
