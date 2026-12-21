import FirebaseCore
import FirebaseMessaging
import UIKit
import UserNotifications

final class PushDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate, MessagingDelegate {
    private var push: PushModel?
    private var pendingToken: String?
    private var pendingTap: [AnyHashable: Any]?

    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
        UNUserNotificationCenter.current().delegate = self
        guard FirebaseApp.app() != nil else { return true }
        Messaging.messaging().delegate = self
        application.registerForRemoteNotifications()
        return true
    }

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        Messaging.messaging().apnsToken = deviceToken
    }

    func attach(_ push: PushModel) {
        self.push = push
        if let token = pendingToken {
            push.token(token)
        }
        if let tap = pendingTap {
            push.tapped(tap)
        }
        pendingToken = nil
        pendingTap = nil
    }

    func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        guard let fcmToken else { return }
        DispatchQueue.main.async {
            if let push = self.push {
                push.token(fcmToken)
            } else {
                self.pendingToken = fcmToken
            }
        }
    }

    func userNotificationCenter(_ center: UNUserNotificationCenter, willPresent notification: UNNotification) async -> UNNotificationPresentationOptions {
        [.banner, .list, .sound]
    }

    @MainActor
    func userNotificationCenter(_ center: UNUserNotificationCenter, didReceive response: UNNotificationResponse) async {
        let data = response.notification.request.content.userInfo
        if let push {
            push.tapped(data)
        } else {
            pendingTap = data
        }
    }
}
