import SwiftUI

struct UpdateScreen: View {
    let onUpdate: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.near) {
                    OttoText(Words.firstRunLabel, .label, color: OttoColors.muted)
                    OttoText(Words.updateRequiredTitle, .state)
                        .fixedSize(horizontal: false, vertical: true)
                        .accessibilityAddTraits(.isHeader)
                    OttoText(Words.updateRequiredLine, .lead, color: OttoColors.muted)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(OttoSpace.section)
            }
            SolidButton(text: Words.updateNow, action: onUpdate)
                .environment(\.footButtons, true)
                .padding(.horizontal, OttoSpace.edge)
                .padding(.bottom, OttoSpace.near)
        }
        .background(OttoColors.page.ignoresSafeArea())
    }
}
