import Combine
import OttoShared

final class VoiceChoiceModel: ObservableObject {
    @Published private(set) var direct: Bool
    @Published private(set) var brain: DirectBrain
    let offered: Bool

    private let phone: OttoPhone

    init(phone: OttoPhone) {
        self.phone = phone
        offered = phone.offersDirectVoice
        direct = phone.directVoice
        brain = phone.directBrain
    }

    func choose(_ on: Bool) {
        phone.useDirectVoice(on: on)
        direct = on
    }

    func pick(_ chosen: DirectBrain) {
        phone.useDirectBrain(brain: chosen)
        brain = chosen
    }

    func homeShown() {
        phone.homeShown()
    }
}
