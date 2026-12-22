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
                OttoText(Words.firstRunLabel, .label, color: OttoColors.muted)
                Spacer(minLength: OttoSpace.near)
                IconKey(icon: .settings, label: Words.settings, action: onSettings)
            }
            .padding(.leading, OttoSpace.section)
            .padding(.trailing, OttoSize.backInset)
            .frame(minHeight: OttoSize.topBar)
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.near) {
                    OttoText(Words.firstRunTitle, .state)
                        .fixedSize(horizontal: false, vertical: true)
                        .accessibilityAddTraits(.isHeader)
                    OttoText(Words.firstRunLine, .lead, color: OttoColors.muted)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(OttoSpace.section)
            }
            foot
        }
        .background(OttoColors.page.ignoresSafeArea())
        .dynamicTypeSize(...TextSizeLimit.home)
    }

    private var foot: some View {
        VStack(alignment: .leading, spacing: 0) {
            OttoText(Words.firstRunWithOtto, .label, color: OttoColors.muted)
                .padding(.horizontal, OttoSpace.section)
            CallPill(callLive: callLive, about: nil, action: onCall)
            OttoText(Words.firstRunTranscripts, .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
                .padding(.horizontal, OttoSpace.section)
                .padding(.bottom, OttoSpace.row)
            TonalButton(text: Words.firstRunChat, action: onChat)
                .environment(\.footButtons, true)
                .padding(.horizontal, OttoSpace.edge)
            TextButton(text: Words.firstRunGarage, action: onGarage)
                .frame(maxWidth: .infinity)
        }
        .padding(.bottom, OttoSpace.near)
    }
}
