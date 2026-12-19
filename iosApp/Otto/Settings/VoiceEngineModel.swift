import Combine
import OttoShared

final class VoiceEngineModel: ObservableObject {
    @Published private(set) var live: Bool

    private let phone: OttoPhone

    init(phone: OttoPhone) {
        self.phone = phone
        live = phone.liveVoice
    }

    func choose(_ chosen: Bool) {
        phone.pickLiveVoice(on: chosen)
        live = chosen
    }
}
