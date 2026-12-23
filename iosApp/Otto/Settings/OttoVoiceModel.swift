import Combine
import OttoShared

final class OttoVoiceModel: ObservableObject {
    @Published private(set) var voice: OttoVoice
    let offered: [OttoVoice]

    private let phone: OttoPhone

    init(phone: OttoPhone) {
        self.phone = phone
        voice = phone.voice
        offered = phone.offeredVoices
    }

    func choose(_ chosen: OttoVoice) {
        phone.chooseVoice(voice: chosen)
        voice = chosen
    }
}
