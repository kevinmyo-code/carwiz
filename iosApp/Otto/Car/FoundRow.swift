import SwiftUI

struct FoundRow: View {
    let label: String
    let value: String
    let source: String
    let ruled: Bool
    var face: OttoType = .heading

    var body: some View {
        VStack(spacing: 0) {
            if ruled {
                RowRule()
            }
            HStack(spacing: OttoSpace.row) {
                Punched(icon: .check)
                    .foregroundStyle(OttoColors.ink)
                VStack(alignment: .leading, spacing: OttoSpace.lines) {
                    OttoText(label, .label, color: OttoColors.muted)
                    OttoText(value, face)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                OttoText(source, .small, color: OttoColors.muted)
            }
            .frame(minHeight: OttoSize.foundRow)
            .accessibilityElement(children: .combine)
        }
    }
}

extension View {
    func arrivesAsFound(place: Int, when moves: Bool) -> some View {
        slidesIn(y: OttoSpace.near, with: moves ? OttoMotion.out(OttoMotion.arrive).delay(Double(place) * OttoMotion.stagger) : nil)
    }
}
