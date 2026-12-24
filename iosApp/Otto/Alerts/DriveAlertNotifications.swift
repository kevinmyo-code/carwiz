import OttoShared
import UserNotifications

final class DriveAlertNotifications: NSObject, DriveAlertPoster {
    func post(notice: DriveAlertNotice) {
        let center = UNUserNotificationCenter.current()
        center.getNotificationSettings { settings in
            guard settings.authorizationStatus == .authorized || settings.authorizationStatus == .provisional else {
                notice.notShown(why: "notifications are not allowed")
                return
            }
            center.add(DriveAlertNotifications.request(notice)) { error in
                if let error {
                    notice.notShown(why: error.localizedDescription)
                } else {
                    notice.shown()
                }
            }
        }
    }

    func takeDown(slot: String) {
        let center = UNUserNotificationCenter.current()
        center.removeDeliveredNotifications(withIdentifiers: [slot])
        center.removePendingNotificationRequests(withIdentifiers: [slot])
    }

    private static func request(_ notice: DriveAlertNotice) -> UNNotificationRequest {
        let words = DriveAlertWords(notice.view)
        let content = UNMutableNotificationContent()
        content.title = words.title
        content.body = words.text
        if let car = notice.car {
            content.subtitle = car
        }
        content.sound = notice.silent ? nil : .default
        content.interruptionLevel = notice.silent ? .passive : .active
        return UNNotificationRequest(identifier: notice.view.slot, content: content, trigger: nil)
    }
}
