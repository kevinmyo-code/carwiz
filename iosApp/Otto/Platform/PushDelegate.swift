import FirebaseCore
import FirebaseMessaging
import UIKit

final class PushDelegate: NSObject, UIApplicationDelegate, MessagingDelegate {
    private var push: PushModel?
    private var pendingToken: String?

    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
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
        pendingToken = nil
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
}
