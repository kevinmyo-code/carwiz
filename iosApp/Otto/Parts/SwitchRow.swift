import SwiftUI

struct SwitchRow: View {
    let title: String
    let help: String?
    let on: Bool
    let onChange: (Bool) -> Void

    var body: some View {
        Button { onChange(!on) } label: {
            HStack(spacing: OttoSpace.row) {
                VStack(alignment: .leading, spacing: OttoSpace.lines) {
                    OttoText(title, .heading)
                    if let help {
                        OttoText(help, .small, color: OttoColors.muted)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                OttoText(on ? Words.switchOn : Words.switchOff, .label, color: on ? OttoColors.ink : OttoColors.muted)
                SwitchTrack(on: on)
            }
            .padding(.vertical, OttoSpace.row)
            .frame(minHeight: OttoSize.switchRow)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(title)
        .accessibilityHint(help ?? "")
        .accessibilityValue(on ? Words.switchOn : Words.switchOff)
        .accessibilityAddTraits(.isToggle)
    }
}

private struct SwitchTrack: View {
    let on: Bool

    private static let width: CGFloat = 52
    private static let height: CGFloat = 32
    private static let thumb: CGFloat = 24
    private static let inset: CGFloat = 4

    var body: some View {
        Capsule()
            .fill(on ? OttoColors.ink : OttoColors.segmentOff)
            .overlay {
                if !on {
                    Capsule().strokeBorder(OttoColors.line, lineWidth: OttoStroke.control)
                }
            }
            .overlay(alignment: on ? .trailing : .leading) {
                Circle()
                    .fill(on ? OttoColors.onInk : OttoColors.card)
                    .frame(width: SwitchTrack.thumb, height: SwitchTrack.thumb)
                    .padding(SwitchTrack.inset)
            }
            .frame(width: SwitchTrack.width, height: SwitchTrack.height)
    }
}
