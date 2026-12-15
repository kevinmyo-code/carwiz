import SwiftUI

struct SwitchRow: View {
    let title: String
    let help: String?
    let on: Bool
    let onChange: (Bool) -> Void

    var body: some View {
        Button { onChange(!on) } label: {
            VStack(spacing: 0) {
                Rectangle().fill(OttoColors.quiet).frame(height: OttoStroke.rule)
                HStack(spacing: OttoSpace.row) {
                    VStack(alignment: .leading, spacing: OttoSpace.lines) {
                        OttoText(title, .heading)
                        if let help {
                            OttoText(help, .small, color: OttoColors.muted)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    OttoText(on ? "On" : "Off", .label, color: on ? OttoColors.ink : OttoColors.muted)
                    SwitchTrack(on: on)
                }
                .padding(.vertical, OttoSpace.row)
                .frame(minHeight: OttoSize.switchRow)
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(title)
        .accessibilityHint(help ?? "")
        .accessibilityValue(on ? "On" : "Off")
        .accessibilityAddTraits(.isToggle)
    }
}

private struct SwitchTrack: View {
    let on: Bool

    private static let width: CGFloat = 52
    private static let height: CGFloat = 30
    private static let thumb: CGFloat = 21
    private static let inset: CGFloat = 3

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: OttoRadius.control)
        shape
            .fill(on ? OttoColors.ink : Color.clear)
            .overlay(shape.strokeBorder(on ? OttoColors.ink : OttoColors.line, lineWidth: OttoStroke.control))
            .overlay(alignment: on ? .trailing : .leading) {
                shape
                    .fill(on ? OttoColors.onInk : OttoColors.line)
                    .frame(width: SwitchTrack.thumb, height: SwitchTrack.thumb)
                    .padding(OttoStroke.control + SwitchTrack.inset)
            }
            .frame(width: SwitchTrack.width, height: SwitchTrack.height)
    }
}
