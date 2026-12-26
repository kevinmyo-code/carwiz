import OttoShared
import SwiftUI

struct AiConsentSheet: View {
    let onAgree: () -> Void
    let onNotNow: () -> Void
    @Environment(\.openURL) private var openURL

    private static let sentTo = [
        Words.aiConsentCartesia,
        Words.aiConsentClaude,
        Words.aiConsentAmazon,
        Words.aiConsentDeeperLook,
    ]

    var body: some View {
        Sheet(title: Words.aiConsentTitle, onDismiss: onNotNow) {
            OttoText(Words.aiConsentLead, .lead)
                .fixedSize(horizontal: false, vertical: true)
            ForEach(AiConsentSheet.sentTo, id: \.self) { line in
                OttoText(line, .body)
                    .fixedSize(horizontal: false, vertical: true)
            }
            OttoText(Words.aiConsentHelpImprove, .body)
                .fixedSize(horizontal: false, vertical: true)
            TextButton(text: Words.privacyPolicy) { openPrivacyPolicy(openURL) }
                .padding(.leading, -OttoSpace.row)
            OttoText(Words.aiConsentFooter, .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
        } buttons: {
            TonalButton(text: Words.notNow, action: onNotNow)
            SolidButton(text: Words.aiConsentAgree, action: onAgree)
        }
    }
}
