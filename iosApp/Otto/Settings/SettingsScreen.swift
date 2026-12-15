import SwiftUI

struct SettingsScreen: View {
    let remembers: Bool
    let onRemembers: (Bool) -> Void
    let onOpenMemory: () -> Void
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            TopBar(title: "Settings", onBack: onBack)
            ScrollView {
                SettingsSection(title: "Your data") {
                    SwitchRow(
                        title: "Remember between calls",
                        help: "Otto keeps short notes from your calls on this phone and uses them in your next calls.",
                        on: remembers,
                        onChange: onRemembers
                    )
                    SecondButton(text: "What Otto remembers", action: onOpenMemory)
                }
                .padding(.horizontal, OttoSpace.gutter)
                .padding(.top, OttoSpace.section)
                .padding(.bottom, OttoSpace.gutter)
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }
}
