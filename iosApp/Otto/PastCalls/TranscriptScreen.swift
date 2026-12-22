import SwiftUI

struct TranscriptScreen: View {
    let call: PastCallsShown.Call
    let callLive: Bool
    let synced: Bool
    let onCall: () -> Void
    let onDelete: () -> Void
    let onBack: () -> Void
    var startsAsking = false

    @State private var asking = false

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    Spacer(minLength: 0)
                    Button { asking = true } label: {
                        Punched(icon: .delete)
                            .foregroundStyle(OttoColors.ink)
                            .frame(width: OttoSize.touch, height: OttoSize.touch)
                    }
                    .accessibilityLabel(Words.deleteCall)
                }
                ScreenTitle(call.title, line: call.timeLine)
                PastTranscript(lines: call.lines)
                CallPill(callLive: callLive, about: nil, action: onCall)
            }
            if asking {
                ConfirmSheet(
                    title: Words.deleteCallTitle,
                    message: Words.deleteCallBody,
                    secondMessage: synced ? Words.deleteOnAllPhones : nil,
                    action: Words.delete,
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
