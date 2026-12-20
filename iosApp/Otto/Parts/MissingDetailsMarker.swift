import SwiftUI

struct MissingDetailsMarker: View {
    let missing: [String]
    var onOpen: (() -> Void)? = nil

    var body: some View {
        if let onOpen {
            Button(action: onOpen) {
                row(chevron: true)
                    .contentShape(RoundedRectangle(cornerRadius: OttoRadius.tile))
            }
            .buttonStyle(.plain)
            .accessibilityElement(children: .combine)
            .accessibilityAddTraits(.isButton)
        } else {
            row(chevron: false)
                .accessibilityElement(children: .combine)
        }
    }

    private func row(chevron: Bool) -> some View {
        HStack(spacing: OttoSpace.row) {
            Chip(text: Words.missingTag, tone: .neutral)
            OttoText(GarageWords.missing(missing), .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
                .frame(maxWidth: .infinity, alignment: .leading)
            if chevron {
                Punched(icon: .next, size: OttoSize.chevron)
                    .foregroundStyle(OttoColors.muted)
            }
        }
        .padding(.horizontal, OttoSpace.block)
        .padding(.vertical, OttoSpace.near)
        .frame(maxWidth: .infinity, minHeight: OttoSize.marker)
        .background(OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.tile))
    }
}
