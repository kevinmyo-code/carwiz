import Combine
import OttoShared

final class VoiceChoiceModel: ObservableObject {
    @Published private(set) var direct: Bool
    @Published private(set) var stack: DirectStack
    let offered: Bool

    private let phone: OttoPhone

    init(phone: OttoPhone) {
        self.phone = phone
        offered = phone.offersDirectVoice
        direct = phone.directVoice
        stack = phone.directStack
    }

    func choose(_ on: Bool) {
        phone.useDirectVoice(on: on)
        direct = on
    }

    func pick(_ chosen: DirectStack) {
        phone.useDirectStack(stack: chosen)
        stack = chosen
    }

    func homeShown() {
        phone.homeShown()
    }
}
