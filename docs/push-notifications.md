# Push notifications

Otto sends recall alerts as push notifications on both apps. Kevin approved the design on 2026-12-21: [Otto push notifications design](https://claude.ai/artifact/C3FjbGaq5ZAGAFhUWxXVM5). Every push goes through Firebase Cloud Messaging (FCM), from Otto's Rails backend, in the same Firebase project that [crash reports](crash-reports.md) use. Firebase in the apps is limited to Crashlytics and messaging.

## How it works

1. Each app gets an FCM token from Firebase. The iPhone app first hands Firebase its APNs token.
2. `PushSync`, in `shared/graph`, sends the token, the phone's time zone, the **Recall alerts** switch, and the year, make, and model of each garage car to `PUT /push_registration`. It sends again when any of them changes, and when the phone gets a new install, such as after **Delete my account**.
3. `RecallWatch`, in the backend, checks each watched car's NHTSA recalls every hour and pushes once when a recall is new for that car. The backend readme's [push notifications](../backend/README.md#push-notifications) section gives the limits: 8 AM to 9 PM local time, one push a day, three a week.
4. A tapped recall opens that car's screen. `RecallTap`, in `shared/graph`, finds the car on both apps.

Android shows pushes on the **Recall alerts** channel and asks for notification permission with the adapter and call permissions. The iPhone app asks when a car is added.

## Set it up

Do the Firebase steps in [crash reports](crash-reports.md#set-it-up) first. Then:

1. In the Google Cloud console for the Firebase project, open **APIs and services** and enable **Firebase Cloud Messaging API**.
2. Under **IAM and admin**, **Service accounts**, create a service account named `otto-push` with only the role **Firebase Cloud Messaging API Admin**. Under **Keys**, add a JSON key.
3. Save the key as a GitHub secret, then delete the file:

   ```sh
   gh secret set FCM_SERVICE_ACCOUNT_JSON --repo kevinmyo-code/carwiz < otto-push.json
   ```

4. Run the **Deploy backend** workflow. The backend logs `push off` at boot while the secret is missing, and sends nothing.
5. After Apple approves the developer account, open **Certificates, Identifiers and Profiles**, **Keys**, and create a key with **Apple Push Notifications service (APNs)**. Download the `.p8` file once. In the Firebase console, open **Project settings**, **Cloud Messaging**, **Apple app configuration**, and upload it with its key id and the team id. Until then, Android gets pushes and the iPhone app does not.

Running cost: none. FCM and APNs are free, and the work runs on the existing Lightsail container.

## Not built yet

The design has four slices. This is slice 1, recall alerts. Report replies, update required, and the local service due and check-in reminders come later.
