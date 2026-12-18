import Combine
import OttoShared

final class HomeWarmUpModel: ObservableObject {
    private let phone: OttoPhone

    init(phone: OttoPhone) {
        self.phone = phone
    }

    func homeShown() {
        phone.homeShown()
    }
}
