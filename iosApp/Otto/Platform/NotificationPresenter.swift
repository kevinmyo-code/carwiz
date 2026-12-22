import UserNotifications

final class NotificationPresenter: NSObject, UNUserNotificationCenterDelegate {
    private var pendingTap: [AnyHashable: Any]?

    var onTap: (([AnyHashable: Any]) -> Void)? {
        didSet {
            guard let onTap, let tap = pendingTap else { return }
            pendingTap = nil
            onTap(tap)
        }
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        let quiet = notification.request.content.interruptionLevel == .passive
        completionHandler(quiet ? [.list] : [.banner, .list, .sound])
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        let data = response.notification.request.content.userInfo
        DispatchQueue.main.async {
            if let onTap = self.onTap {
                onTap(data)
            } else {
                self.pendingTap = data
            }
            completionHandler()
        }
    }
}
