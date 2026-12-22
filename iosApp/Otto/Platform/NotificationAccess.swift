import Combine
import OttoShared
import UserNotifications

final class NotificationAccess: NSObject, ObservableObject, NotificationPrompt {
    @Published private(set) var denied = false

    func ask() {
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound]) { [weak self] _, error in
            if let error {
                NSLog("Otto/Notifications permission not asked: %@", error.localizedDescription)
            }
            self?.refresh()
        }
    }

    func refresh() {
        UNUserNotificationCenter.current().getNotificationSettings { [weak self] settings in
            let denied = settings.authorizationStatus == .denied
            DispatchQueue.main.async {
                self?.denied = denied
            }
        }
    }
}
