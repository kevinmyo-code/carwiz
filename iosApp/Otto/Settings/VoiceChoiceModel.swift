import Combine
import OttoShared

final class VoiceChoiceModel: ObservableObject {
    @Published private(set) var direct: Bool
    let offered: Bool

    private let phone: OttoPhone

    init(phone: OttoPhone) {
        self.phone = phone
        offered = phone.offersDirectVoice
        direct = phone.directVoice
    }

    func choose(_ on: Bool) {
        phone.useDirectVoice(on: on)
        direct = on
    }
}
