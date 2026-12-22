import SwiftUI

struct OptionRow: View {
    let title: String
    var line: String? = nil
    let on: Bool
    var ruled = false
    let onPick: () -> Void

    var body: some View {
        Button(action: onPick) {
            VStack(spacing: 0) {
                if ruled {
                    RowRule()
                }
                HStack(spacing: OttoSpace.row) {
                    VStack(alignment: .leading, spacing: OttoSpace.lines) {
                        OttoText(title, .heading)
                            .fixedSize(horizontal: false, vertical: true)
                        if let line {
                            Muted(text: line)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    Circle()
                        .strokeBorder(OttoColors.ink, lineWidth: on ? OttoStroke.ringOn : OttoStroke.ring)
                        .frame(width: OttoSize.radio, height: OttoSize.radio)
                }
                .padding(.vertical, OttoSpace.row)
                .frame(minHeight: OttoSize.optionRow)
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(on ? .isSelected : [])
    }
}
