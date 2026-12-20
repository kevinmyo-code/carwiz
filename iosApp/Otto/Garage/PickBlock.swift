import SwiftUI

struct CarNameLine: View {
    let name: String
    let selected: Bool
    var enabled = true

    var body: some View {
        HStack(spacing: OttoSpace.near) {
            OttoText(name, .subtitle, color: enabled ? OttoColors.ink : OttoColors.muted)
                .lineLimit(1)
                .truncationMode(.tail)
            if selected {
                Chip(text: Words.selectedTag, tone: .selected)
            }
        }
    }
}

extension View {
    func pickBlock(selected: Bool) -> some View {
        background(OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.block))
            .overlay {
                if selected {
                    RoundedRectangle(cornerRadius: OttoRadius.block)
                        .strokeBorder(OttoColors.ink, lineWidth: OttoStroke.selectedRing)
                }
            }
    }
}
