import OttoShared
import SwiftUI

struct AiConsentSheet: View {
    let onAgree: () -> Void
    let onNotNow: () -> Void
    @Environment(\.openURL) private var openURL

    private static let sentTo = [
        "Cartesia: the sound of your voice during a call, to turn it into text, and Otto's replies, to speak them.",
        "Anthropic's Claude, on Amazon Bedrock: what you say or type, photos you send, and your car's details, codes, and readings, to write Otto's answers.",
    ]

    var body: some View {
        Sheet(title: "Before you talk to Otto", onDismiss: onNotNow) {
            OttoText("Otto's voice and answers come from AI services run by other companies. To talk with Otto, the app sends them:", .lead)
                .fixedSize(horizontal: false, vertical: true)
            ForEach(AiConsentSheet.sentTo, id: \.self) { line in
                OttoText(line, .body)
                    .fixedSize(horizontal: false, vertical: true)
            }
            OttoText("Otto does not send them the VIN it reads from your car, and keeps no recordings of your voice. Cartesia may use what it receives to improve its models.", .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
            TextButton(text: "Privacy policy") { openPrivacyPolicy(openURL) }
        } buttons: {
            TonalButton(text: "Not now", action: onNotNow)
            SolidButton(text: "Agree and continue", action: onAgree)
        }
    }
}
