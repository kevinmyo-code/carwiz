import SwiftUI

struct FoundRow: View {
    let label: String
    let value: String
    let source: String
    let ruled: Bool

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
                    OttoText(value, .heading)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                OttoText(source, .small, color: OttoColors.muted)
            }
            .frame(minHeight: OttoSize.foundRow)
            .accessibilityElement(children: .combine)
        }
    }
}

extension AnyTransition {
    static func found(place: Int, moves: Bool) -> AnyTransition {
        guard moves else { return .identity }
        return .asymmetric(
            insertion: .offset(y: OttoSpace.near)
                .combined(with: .opacity)
                .animation(OttoMotion.out(OttoMotion.arrive).delay(Double(place) * OttoMotion.stagger)),
            removal: .identity
        )
    }
}
