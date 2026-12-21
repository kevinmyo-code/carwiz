import SwiftUI

struct LiveCallScreen: View {
    @EnvironmentObject private var call: CallModel
    @EnvironmentObject private var garage: GarageModel
    @Environment(\.scenePhase) private var scenePhase
    @State private var chatOpen = false

    var body: some View {
        CallScreen(
            shown: (call.shown ?? CallShown.ringing).chatting(chatOpen),
            car: callCar,
            time: nil,
            startedAt: call.startedAt,
            demoVoice: call.demoVoice,
            onLeave: call.leave,
            onHangUp: call.hangUp,
            onSwitch: call.switchTo,
            onChat: { chatOpen = $0 },
            onMute: call.mute,
            onType: call.type,
            onPhoto: call.photoChosen,
            photoTrouble: call.photoTrouble,
            mic: call.mic,
            onOpenSettings: call.openSettings
        )
        .onChange(of: scenePhase) { _, phase in
            if phase == .active {
                call.checkMic()
            }
        }
    }

    private var callCar: String? {
        switch garage.shown.home {
        case let .own(car):
            return car.name
        case .another:
            return GarageWords.anotherCar
        case .none:
            return nil
        }
    }
}
