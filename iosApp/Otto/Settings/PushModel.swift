import Combine
import OttoShared
import UserNotifications

final class PushModel: ObservableObject {
    @Published private(set) var recallAlerts: Bool
    @Published private(set) var tappedCar: String?

    private let phone: OttoPhone

    init(phone: OttoPhone) {
        self.phone = phone
        recallAlerts = phone.recallAlerts
    }

    func chooseRecallAlerts(_ chosen: Bool) {
        phone.recallAlert(on: chosen)
        recallAlerts = chosen
    }

    func askPermission() {
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge]) { _, _ in }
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
