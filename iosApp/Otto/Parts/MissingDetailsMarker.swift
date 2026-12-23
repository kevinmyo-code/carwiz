import SwiftUI

struct MissingDetailsMarker: View {
    let missing: [String]
    let onOpen: () -> Void

    var body: some View {
        Button(action: onOpen) {
            row
                .contentShape(RoundedRectangle(cornerRadius: OttoRadius.tile))
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
    }

    private var row: some View {
        HStack(spacing: OttoSpace.row) {
            Chip(text: Words.missingTag, tone: .neutral)
            OttoText(GarageWords.missing(missing), .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
                .frame(maxWidth: .infinity, alignment: .leading)
            Punched(icon: .next, size: OttoSize.chevron)
                .foregroundStyle(OttoColors.muted)
        }
        .padding(.horizontal, OttoSpace.block)
        .padding(.vertical, OttoSpace.near)
        .frame(maxWidth: .infinity, minHeight: OttoSize.marker)
        .background(OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.tile))
    }
}
