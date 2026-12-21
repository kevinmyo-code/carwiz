import Combine
import OttoShared

final class UpdateModel: ObservableObject {
    @Published private(set) var ask: UpdateAsk?

    private let phone: OttoPhone
    private var watch: CallWatch?

    init(phone: OttoPhone) {
        self.phone = phone
        watch = phone.watchUpdates { [weak self] ask in
            self?.ask = ask
        }
    }

    func notNow() {
        phone.updateNotNow()
    }
}
