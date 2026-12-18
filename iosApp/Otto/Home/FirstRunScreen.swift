import SwiftUI

struct FirstRunScreen: View {
    let callLive: Bool
    let onCall: () -> Void
    let onChat: () -> Void
    let onGarage: () -> Void
    let onSettings: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: 0) {
                OttoText("Otto · your mechanic", .label, color: OttoColors.muted)
                Spacer(minLength: OttoSpace.near)
                IconKey(icon: .settings, label: "Settings", action: onSettings)
            }
            .padding(.leading, OttoSpace.section)
            .padding(.trailing, OttoSize.backInset)
            .frame(minHeight: OttoSize.topBar)
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.near) {
                    OttoText("Set up your first car", .state)
                        .fixedSize(horizontal: false, vertical: true)
                        .accessibilityAddTraits(.isHeader)
                    OttoText("Otto asks what he needs to know about your car and saves your answers.", .lead, color: OttoColors.muted)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(OttoSpace.section)
            }
            foot
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    private var foot: some View {
        VStack(alignment: .leading, spacing: 0) {
            OttoText("Do it with Otto", .label, color: OttoColors.muted)
                .padding(.horizontal, OttoSpace.section)
            CallPill(callLive: callLive, about: nil, action: onCall)
            OttoText("Otto keeps a text transcript of your calls to get better. No audio. Turn it off in Settings.", .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
                .padding(.horizontal, OttoSpace.section)
                .padding(.bottom, OttoSpace.row)
            TonalButton(text: "Chat with Otto", action: onChat)
                .environment(\.footButtons, true)
                .padding(.horizontal, OttoSpace.edge)
            TextButton(text: "Open the garage", action: onGarage)
                .frame(maxWidth: .infinity)
        }
        .padding(.bottom, OttoSpace.near)
    }
}
