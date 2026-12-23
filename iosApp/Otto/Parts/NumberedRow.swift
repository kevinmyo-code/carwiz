import SwiftUI

struct NumberedRow: View {
    let number: Int?
    let title: String
    var detail: String? = nil
    let ruled: Bool

    static let textInset = NumberDisc.size + OttoSpace.row

    var body: some View {
        LogRow(ruled: ruled) {
            if let number {
                NumberDisc(number: number)
            }
            VStack(alignment: .leading, spacing: 0) {
                OttoText(title, .strong)
                if let detail {
                    OttoText(detail, .small, color: OttoColors.muted)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

private struct NumberDisc: View {
    let number: Int

    static let size: CGFloat = 22

    var body: some View {
        OttoText("\(number)", OttoType.code.sized(13, line: 16), color: OttoColors.card)
            .frame(width: NumberDisc.size, height: NumberDisc.size)
            .background(OttoColors.ink, in: Circle())
    }
}
