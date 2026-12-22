import SwiftUI
import UIKit

struct PdfColumns {
    let left: CGFloat
    let width: CGFloat
    let showsCost: Bool

    var mileageX: CGFloat { left + PdfColumns.dateWidth + PdfColumns.gap }
    var workX: CGFloat { mileageX + PdfColumns.mileageWidth + PdfColumns.gap }
    var costX: CGFloat { left + width - PdfColumns.costWidth }
    var workWidth: CGFloat { (showsCost ? costX - PdfColumns.gap : left + width) - workX }

    var head: PdfRow {
        let font = PdfText.font(.label, size: 8.5)
        return PdfRow(
            columns: self,
            date: PdfText.words(LogbookWords.dateLabel, font, OttoColors.paperMuted),
            mileage: PdfText.words(LogbookWords.mileageLabel, font, OttoColors.paperMuted, align: .right),
            work: PdfText.words(LogbookWords.descriptionLabel, font, OttoColors.paperMuted),
            cost: PdfText.words(LogbookWords.costLabel, font, OttoColors.paperMuted, align: .right),
            under: nil,
            rule: PdfRule(thick: 1, color: OttoColors.onPaper)
        )
    }

    func row(_ line: Logbook.Line) -> PdfRow {
        let body = PdfText.font(.body, size: 10)
        let code = PdfText.font(.code, size: 9.5)
        return PdfRow(
            columns: self,
            date: PdfText.words(ShareHistoryWords.date(line), body, OttoColors.paperMuted),
            mileage: PdfText.words(ShareHistoryWords.mileage(line), code, OttoColors.onPaper, align: .right),
            work: work(line),
            cost: PdfText.words(ShareHistoryWords.cost(line), code, OttoColors.onPaper, align: .right),
            under: ShareHistoryWords.under(line).map { PdfText.words($0, PdfText.font(.small, size: 8.5), OttoColors.paperMuted) },
            rule: PdfRule(thick: 0.5, color: OttoColors.paperRule)
        )
    }

    private func work(_ line: Logbook.Line) -> NSAttributedString {
        let strong = PdfText.font(.strong, size: 10)
        guard let tag = ShareHistoryWords.tag(line) else {
            return PdfText.words(ShareHistoryWords.work(line), strong, OttoColors.onPaper)
        }
        let tagged = NSMutableAttributedString(attributedString: PdfText.words("\(tag)  ", strong, OttoColors.paperMuted))
        tagged.append(PdfText.words(ShareHistoryWords.work(line), PdfText.font(.code, size: 9.5), OttoColors.onPaper))
        return tagged
    }

    static let dateWidth: CGFloat = 92
    static let mileageWidth: CGFloat = 60
    static let costWidth: CGFloat = 64
    private static let gap: CGFloat = 12
}

struct PdfRow {
    let columns: PdfColumns
    let date: NSAttributedString
    let mileage: NSAttributedString
    let work: NSAttributedString
    let cost: NSAttributedString
    let under: NSAttributedString?
    let rule: PdfRule

    var piece: PdfPiece {
        PdfPiece(height: height, draw: draw)
    }

    private var height: CGFloat {
        PdfRow.pad * 2 + cells + rule.thick
    }

    private func draw(top: CGFloat) {
        let y = top + PdfRow.pad
        PdfText.draw(date, x: columns.left, top: y, width: PdfColumns.dateWidth)
        PdfText.draw(mileage, x: columns.mileageX, top: y, width: PdfColumns.mileageWidth)
        PdfText.draw(work, x: columns.workX, top: y, width: columns.workWidth)
        if let under {
            PdfText.draw(under, x: columns.workX, top: y + PdfText.height(work, width: columns.workWidth) + PdfRow.underGap, width: columns.workWidth)
        }
        if columns.showsCost {
            PdfText.draw(cost, x: columns.costX, top: y, width: PdfColumns.costWidth)
        }
        PdfText.rule(x: columns.left, top: top + height - rule.thick, width: columns.width, thick: rule.thick, color: rule.color)
    }

    private var cells: CGFloat {
        let workColumn = PdfText.height(work, width: columns.workWidth) + (under.map { PdfRow.underGap + PdfText.height($0, width: columns.workWidth) } ?? 0)
        return max(PdfText.height(date, width: PdfColumns.dateWidth), PdfText.height(mileage, width: PdfColumns.mileageWidth), PdfText.height(cost, width: PdfColumns.costWidth), workColumn)
    }

    private static let pad: CGFloat = 6
    private static let underGap: CGFloat = 2
}

struct PdfRule {
    let thick: CGFloat
    let color: Color
}
