import SwiftUI

struct AnotherCarRow: View {
    let selected: Bool
    let enabled: Bool
    let onPick: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            Rectangle().fill(OttoColors.quiet).frame(height: OttoStroke.rule)
            Button(action: onPick) {
                VStack(alignment: .leading, spacing: OttoSpace.lines) {
                    HStack(spacing: OttoSpace.near) {
                        OttoText("Another car", .heading, color: enabled ? OttoColors.ink : OttoColors.muted)
                        if selected {
                            Tag(text: "Selected")
                        }
                    }
                    OttoText("Not in your garage. Otto saves nothing about it.", .small, color: OttoColors.muted)
                }
                .frame(maxWidth: .infinity, minHeight: OttoSize.listRow - 2 * OttoSpace.row, alignment: .leading)
                .padding(.vertical, OttoSpace.row)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .disabled(!enabled)
        }
    }
}
