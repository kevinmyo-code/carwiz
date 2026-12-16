import SwiftUI

struct TranscriptScreen: View {
    let call: PastCallsShown.Call
    let callLive: Bool
    let onCall: () -> Void
    let onDelete: () -> Void
    let onBack: () -> Void
    var startsAsking = false

    @State private var asking = false

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    VStack(alignment: .leading, spacing: OttoSpace.lines) {
                        OttoText(call.title, .title)
                            .accessibilityAddTraits(.isHeader)
                        OttoText(call.timeLine, .label, color: OttoColors.muted)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    Button { asking = true } label: {
                        Punched(icon: .delete)
                            .foregroundStyle(OttoColors.muted)
                            .frame(width: OttoSize.touch, height: OttoSize.touch)
                    }
                    .accessibilityLabel("Delete this call")
                }
                PastTranscript(lines: call.lines)
                FootBar {
                    CallButton(text: callLive ? "Return to call" : "Call Otto", action: onCall)
                }
            }
            if asking {
                ConfirmSheet(
                    title: "Delete this call?",
                    message: "Otto deletes its transcript from this phone and any copy sent to Otto's server, and forgets what Otto learned only from this call.",
                    action: "Delete",
                    onConfirm: {
                        asking = false
                        onDelete()
                    },
                    onDismiss: { asking = false }
                )
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
        .onAppear {
            asking = startsAsking
        }
    }
}
