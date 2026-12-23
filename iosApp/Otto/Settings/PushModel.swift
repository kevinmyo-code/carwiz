import Combine
import OttoShared

final class PushModel: ObservableObject {
    @Published private(set) var recallAlerts: Bool
    @Published private(set) var carAlerts: Bool
    @Published private(set) var tappedCar: String?

    private let phone: OttoPhone

    init(phone: OttoPhone) {
        self.phone = phone
        recallAlerts = phone.recallAlerts
        carAlerts = phone.carAlerts
    }

    func chooseRecallAlerts(_ chosen: Bool) {
        phone.recallAlert(on: chosen)
        recallAlerts = chosen
    }

    func chooseCarAlerts(_ chosen: Bool) {
        phone.carAlert(on: chosen)
        carAlerts = chosen
    }

    func token(_ token: String) {
        phone.pushToken(token: token)
    }

    func tapped(_ data: [AnyHashable: Any]) {
        tappedCar = phone.recallCar(data: data)
    }

    func tapOpened() {
        tappedCar = nil
    }
}
