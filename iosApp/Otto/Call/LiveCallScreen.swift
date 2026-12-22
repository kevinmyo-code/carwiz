import SwiftUI

struct LiveCallScreen: View {
    let shown: CallShown
    let car: String?
    let startedAt: Date?
    let photoTrouble: PhotoTrouble?
    let mic: MicAccess
    @EnvironmentObject private var call: CallModel
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        CallScreen(
            shown: shown.chatting(call.chatOpen),
            car: car,
            time: nil,
            startedAt: startedAt,
            demoVoice: call.demoVoice,
            onLeave: call.leave,
            onHangUp: call.hangUp,
            onSwitch: call.switchTo,
            onChat: { call.chatOpen = $0 },
            onMute: call.mute,
            onType: call.type,
            onPhoto: { call.photoAsked = $0 },
            photoTrouble: photoTrouble,
            mic: mic,
            onOpenSettings: call.openSettings
        )
        .modifier(PhotoPickers(asked: $call.photoAsked, onChosen: call.photoChosen))
        .onChange(of: scenePhase) { _, phase in
            if phase == .active {
                call.checkMic()
            }
        }
    }
}
