import FirebaseCore
import FirebaseCrashlytics

enum CrashReports {
    static func start(collecting on: Bool) {
        guard Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil else { return }
        FirebaseApp.configure()
        collect(on)
    }

    static func collect(_ on: Bool) {
        guard FirebaseApp.app() != nil else { return }
        let crashlytics = Crashlytics.crashlytics()
        crashlytics.setCrashlyticsCollectionEnabled(on)
        if !on {
            crashlytics.deleteUnsentReports()
        }
    }
}
