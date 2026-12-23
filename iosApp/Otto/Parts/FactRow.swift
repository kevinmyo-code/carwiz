import SwiftUI

struct FactRow: View {
    let name: String
    let value: String
    var face: OttoType = .heading

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            RowRule()
            ViewThatFits(in: .horizontal) {
                HStack(spacing: OttoSpace.row) {
                    label
                    Spacer(minLength: 0)
                    OttoText(value, face)
                }
                VStack(alignment: .leading, spacing: 0) {
                    label
                    OttoText(value, face)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .padding(.vertical, OttoSpace.near)
            .frame(minHeight: OttoSize.touch)
            .accessibilityElement(children: .combine)
        }
    }

    private var label: some View {
        OttoText(name, .body, color: OttoColors.muted)
    }
}
