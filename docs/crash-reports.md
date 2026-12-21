# Crash reports

Both apps send crash reports to Firebase Crashlytics while **Help improve Otto** is on. This is separate from Otto's own diagnostic log, which also keeps the crash's stack trace and sends it to Otto's backend. Crashlytics adds grouping, counts, and symbolized traces in the Firebase console.

## How it works

- Android reads `androidApp/google-services.json`, and the iPhone reads `iosApp/Otto/GoogleService-Info.plist`. Neither file is committed, because the repository is public, and `.gitignore` lists both. CI writes them from repository secrets.
- A build without the file builds and runs with no crash reporting. Android applies the Google services and Crashlytics Gradle plugins only when the file exists, and the iPhone configures Firebase only when the plist is in the bundle. Pull request builds and cloud sessions build this way.
- Each app turns collection off in its manifest or `Info.plist`, so nothing is sent before the app reads the switch. At launch, and each time the switch changes, the app turns collection on or off. Turning it off also deletes reports not sent yet.
- On Android, `release-aab.yml` writes `GOOGLE_SERVICES_JSON` before the bundle build. The Crashlytics Gradle plugin then uploads the R8 mapping file during `bundleRelease`. Without the secret, the run warns and ships a bundle with no crash reporting.
- On the iPhone, `ios-release.yml` writes `GOOGLE_SERVICE_INFO_PLIST`. A TestFlight upload needs it, and uploads the archive's dSYMs to Crashlytics with Firebase's `upload-symbols`.
- Otto's own crash catcher passes each crash on to Crashlytics' handler after it saves the log.
- The same Firebase project serves push notifications. Add Firebase SDKs on top of this setup, and keep one `FirebaseApp.configure()` on the iPhone.

## Set it up

Kevin does this once, in a browser.

1. Open <https://console.firebase.google.com>, sign in with the Google account that owns the Play developer account, and click **Create a project**. Name it `Otto`. Turn **Google Analytics** off. Otto does not use it.
2. In the project, click the Android icon. Package name `com.kevinmyo.otto`, nickname `Otto Android`. Skip the SHA-1. Click **Register app**, then **Download google-services.json**. Skip the remaining steps.
3. Click **Add app**, then the iOS icon. Bundle ID `com.kevinmyo.otto`, nickname `Otto iPhone`. Leave the App Store ID empty. Click **Register app**, then **Download GoogleService-Info.plist**. Skip the remaining steps.
4. In the left menu, open **Run**, then **Crashlytics**, and click **Enable Crashlytics** if the page shows it.
5. Open <https://github.com/kevinmyo-code/carwiz/settings/secrets/actions> and click **New repository secret** twice:
   - Name `GOOGLE_SERVICES_JSON`. Paste the whole text of `google-services.json`.
   - Name `GOOGLE_SERVICE_INFO_PLIST`. Paste the whole text of `GoogleService-Info.plist`.
6. Delete both downloaded files, or keep them outside the repository folder. Never commit them.

The next merge to `dev` ships a Play internal build with crash reports. The Crashlytics dashboard fills in after the first crash, or after the app's first launch with the switch on.

The two files hold the Firebase API key and app ids. Google treats them as public client config, and the apps ship them inside every build. They stay out of the repository so that a fork does not send reports to Otto's project. Restrict the key in Google Cloud if abuse appears.

## Check a build

- Android: after the release run, open **Crashlytics** in the Firebase console. The app appears once a build with the config starts. The run log shows `uploadCrashlyticsMappingFileRelease`.
- iPhone: the TestFlight run log shows `upload-symbols` finishing. Crashlytics lists missing dSYMs under **Settings** if one did not upload.
