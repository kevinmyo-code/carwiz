import SwiftUI

struct MemoryRow: View {
    let row: MemoryShown.Row
    let onForget: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            Rectangle().fill(OttoColors.quiet).frame(height: OttoStroke.rule)
            HStack(spacing: OttoSpace.row) {
                VStack(alignment: .leading, spacing: OttoSpace.tight) {
                    if let label = row.label {
                        OttoText(label, .label, color: OttoColors.muted)
                    }
                    OttoText(row.text, .lead)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                Button(action: onForget) {
                    Punched(icon: .delete)
                        .foregroundStyle(OttoColors.muted)
                        .frame(width: OttoSize.touch, height: OttoSize.touch)
                }
                .accessibilityLabel("Forget \(row.text)")
            }
            .padding(.vertical, OttoSpace.near)
            .frame(minHeight: OttoSize.switchRow)
        }
        .padding(.horizontal, OttoSpace.gutter)
    }
}
