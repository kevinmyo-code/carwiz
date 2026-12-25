# Release Otto

Otto ships one build up a ladder of tracks and never rebuilds it. Kevin chose this flow on 2026-12-20, with a release starting only when he says ship.

| Step | Who gets it | Android | iPhone |
| --- | --- | --- | --- |
| Every merge to `dev` | Kevin | Play internal testing | TestFlight internal group, once Kevin enrolls |
| Each release, a merge to `master` | Kevin's friends | Play closed test, "Closed testing - Alpha" | TestFlight external group, not built yet |
| Public launch | Everyone | Production, staged rollout | App Store phased release, not built yet |

## How a build reaches internal testing

The `release-aab` workflow builds a signed Android App Bundle (AAB) of Otto, keeps it as a workflow artifact, and releases it to the internal testing track on Google Play. Testers on that track get the update through the Play Store on their own.

The workflow runs on every push to `dev`, which is every merged pull request, and when you start it by hand. It reads four repository secrets and three repository variables. Commit none of the values on this page. The upload keystore and its passwords go only into GitHub secrets and your password manager.

## How a release ships

A release starts only when Kevin says ship. A session then opens a pull request from `dev` into `master`. It merges on its own once CI passes, with a merge commit, never a squash or a rebase. A session opens the pull request, not a workflow, because GitHub runs no checks on a pull request that a workflow token opens.

The merge to `master` starts the `release` workflow, which runs these jobs in order:

1. `plan` finds the `dev` commit that the release ships, the second parent of the merge commit. It fails when the merge commit has no second parent.
2. `backend` runs `deploy-backend` when `backend/` or `deploy-backend.yml` changed since the commit that the tag `backend-live` names. It goes first, so that the backend is live before friends get the app that needs it. After a deploy that reaches ACTIVE, `deploy-backend` moves `backend-live` to the commit it deployed, whether a release or a person started it. A failed deploy leaves the tag where it was, so the next release deploys the backend again even if it changes only the app. Without the tag, the release deploys the backend. When the tag cannot move, the deploy still counts, and the workflow warns that the next release deploys again.
3. `android` runs only when the deploy succeeded or there was nothing to deploy. It waits for the `release-aab` run of that `dev` commit, then moves its version code to the closed test, which sends it to Google's review. The bundle is the one that Kevin already has from internal testing. Its "What's new" text lists the notes for users added since the last release.
4. `tag` tags the merge commit `v<version name>`, such as `v0.1.312`, and publishes a GitHub release with notes that GitHub writes from the merged pull requests.

The same merge starts `save-keys`, which [saves a copy of every key in AWS](aws-setup.md#every-key-has-a-copy-in-aws). It runs on its own, so the release goes on when it fails.

A deploy that fails, runs out of time, or is cancelled stops the release before the app. GitHub keeps one waiting deploy. When you start a deploy by hand while another one runs, GitHub cancels the release's waiting deploy. Fix the cause, then run the rest of the release:

```
gh run rerun <release run ID> --failed --repo kevinmyo-code/carwiz
```

`--failed` also repeats a cancelled deploy. The app and the tag follow when it succeeds.

The release also stops when Google Play refused its build from `dev`. Rerun that `release-aab` run first, and then the release in the same way.

To undo a release, revert the pull request on `dev` and ship again. Google Play has no way to take a build back from a track, so the fix is a newer build.

There is one backend. A build on internal testing can need a backend change that is not on `master` yet, so a backend change must keep working with the app on the closed test.

## The package id is permanent

Google Play says that package names are unique and permanent, and that they cannot be deleted or reused. So the first bundle that you upload fixes the application id of that app in Play Console. An upload to the internal testing track counts. The id is `com.kevinmyo.otto`, set by `otto.applicationId` in `gradle.properties`. Creating the app in Play Console with that id also registers it for Android developer verification. The `namespace` in `androidApp/build.gradle.kts` is the Kotlin package of the source code. It does not need to change with the application id.

## What Play App Signing means for the upload key

Google Play requires Play App Signing for every app created after August 2021. Play App Signing uses two keys:

- Google holds the app signing key. Google signs the APKs that testers and users install with that key, and you never get a copy.
- You hold the upload key. You sign each bundle with it, and Google checks that signature before it accepts the bundle.

When you upload the first bundle and let Google generate the app signing key, the key that signed that bundle becomes the upload key. Every later bundle must carry the same upload key.

If you lose the upload key, or if someone else gets it, make a new one and request an upload key reset in Play Console. The reset does not touch the app signing key, so installed copies of Otto keep updating. Without Play App Signing, a lost key would end all updates to the app.

## Create the upload key

Run `keytool` on your laptop, outside the repository folder. `keytool` comes with any JDK, including the one inside Android Studio.

```
keytool -genkeypair -v -keystore otto-upload.jks -storetype PKCS12 -alias upload -keyalg RSA -keysize 4096 -validity 10000
```

`keytool` asks for a keystore password and for the name on the certificate. Use a password of 32 letters and digits, and keep it in your password manager. The certificate name does not appear in the app. The key stays valid for 10,000 days, about 27 years. Google recommends at least 25 years.

A PKCS12 keystore uses the keystore password for the key too. So `ANDROID_UPLOAD_KEY_PASSWORD` gets the same value as `ANDROID_UPLOAD_KEYSTORE_PASSWORD`.

Keep `otto-upload.jks` in your password manager as a file attachment. GitHub secrets cannot be read back, so the GitHub copy is not a backup. [Each release also saves a copy in AWS](aws-setup.md#every-key-has-a-copy-in-aws).

## Add the secrets

Encode the keystore as base64 and pipe it straight into the secret, so that it never shows in a terminal:

```
base64 < otto-upload.jks | gh secret set ANDROID_UPLOAD_KEYSTORE_BASE64 --repo kevinmyo-code/carwiz
gh secret set ANDROID_UPLOAD_KEYSTORE_PASSWORD --repo kevinmyo-code/carwiz
gh secret set ANDROID_UPLOAD_KEY_PASSWORD --repo kevinmyo-code/carwiz
gh secret set ANDROID_UPLOAD_KEY_ALIAS --repo kevinmyo-code/carwiz --body upload
```

`gh secret set` asks for each password, so the passwords stay out of the shell history. In the browser, open **Settings**, choose **Secrets and variables**, choose **Actions**, and add each one with **New repository secret**. To paste the keystore there, copy the output of `base64 < otto-upload.jks` into the value field.

| Secret | Value |
| --- | --- |
| `ANDROID_UPLOAD_KEYSTORE_BASE64` | The keystore file, encoded as base64. |
| `ANDROID_UPLOAD_KEYSTORE_PASSWORD` | The keystore password. |
| `ANDROID_UPLOAD_KEY_ALIAS` | The key alias, `upload` if you used the command above. |
| `ANDROID_UPLOAD_KEY_PASSWORD` | The key password, the same as the keystore password for a PKCS12 keystore. |
| `GOOGLE_SERVICES_JSON` | The whole text of `google-services.json`, for crash reports. Without it the bundle ships with no crash reporting. See [crash reports](crash-reports.md#set-it-up). |

A release build gets its voice keys from the backend, so the workflow also needs the repository variable `OTTO_BACKEND_URL`. The `checks` workflow reads the same variable. Set it to the public domain of the Lightsail container service from [the AWS setup](aws-setup.md#what-to-hand-back), if it is not set yet:

```
gh variable set OTTO_BACKEND_URL --repo kevinmyo-code/carwiz --body https://<container service public domain>
```

## Run the workflow

GitHub offers a manual run only for a workflow file that is on the default branch, `dev`. Start a run on the branch that holds the code you want to test:

```
gh workflow run release-aab.yml --repo kevinmyo-code/carwiz --ref dev
gh run watch --repo kevinmyo-code/carwiz
```

To give testers a different version name, add `-f version_name=0.2.0`. With no version name, the run takes the major and minor of `otto.versionName` from `gradle.properties` and adds the version code, such as `0.1.312`.

In the browser, open **Actions**, choose **release-aab**, and choose **Run workflow**. Pick the branch, and fill in the version name if you want one.

A good run is green. Its signature check prints the version code and the SHA-256 fingerprint of the upload certificate. After the first upload, Play Console shows the same fingerprint as the upload certificate on its app signing page.

A run fails in these cases:

- A secret or the `OTTO_BACKEND_URL` variable is missing. The first step names each missing value.
- The keystore secret is not base64, the keystore password is wrong, or the keystore holds no key with that alias. The decode step says which.
- The bundle is not signed with the upload key. The signature check fails, and the run keeps no artifact.
- Google Play refuses the release. The release step prints Google's error. A common cause is a version code that Play has already seen.
- Google Play answers `Daily save quota exceeded`. Nothing is wrong with the build. Play limits how many times a day an app can be updated. Every merge to `dev` is one update, and moving a build to the closed test is one more. Google publishes neither the limit nor the time when it resets. On 2026-12-22, Play let about 50 updates through and then refused every build from 08:06 to 18:11 UTC. It took the next one at 20:50 UTC. So the limit seems to reset once a day between 18:11 and 20:50 UTC, which is 12:11 to 2:50 PM in Chicago. After the reset, the next merge brings the newest build. You can also rerun the newest failed run, but not an older one, because that would offer testers an older build. On a busy day, merge pull requests close together. While one build runs, GitHub keeps only the newest one waiting, so a group of merges within about 5 minutes costs two updates.

## Let the workflow release to Google Play

The `release-aab` and `release` workflows sign in to Google Play without a stored key. GitHub gives each run a short-lived OpenID Connect token, Google Cloud's workload identity federation trades it for an access token of a service account, and Play Console lets that service account release the app. Only runs on `dev` and `master` in this repository can take the service account's identity.

The two repository variables hold names, not secrets:

| Variable | What it holds |
| --- | --- |
| `PLAY_WORKLOAD_IDENTITY_PROVIDER` | The full name of the workload identity provider, `projects/<project number>/locations/global/workloadIdentityPools/github/providers/carwiz`. |
| `PLAY_SERVICE_ACCOUNT` | The service account's email, `otto-play-release@<project id>.iam.gserviceaccount.com`. |

Set them up once, with `gcloud` signed in to the Google Cloud project that holds Otto's other Google services:

```
project=<project id>
number=$(gcloud projects describe "$project" --format='value(projectNumber)')
gcloud services enable androidpublisher.googleapis.com iamcredentials.googleapis.com sts.googleapis.com --project "$project"
gcloud iam service-accounts create otto-play-release --project "$project" --display-name "Otto Play release"
gcloud iam workload-identity-pools create github --project "$project" --location global
gcloud iam workload-identity-pools providers create-oidc carwiz --project "$project" --location global \
  --workload-identity-pool github --issuer-uri https://token.actions.githubusercontent.com \
  --attribute-mapping 'google.subject=assertion.sub,attribute.repository=assertion.repository,attribute.ref=assertion.ref' \
  --attribute-condition "assertion.repository == 'kevinmyo-code/carwiz' && assertion.ref in ['refs/heads/dev', 'refs/heads/master']"
gcloud iam service-accounts add-iam-policy-binding "otto-play-release@$project.iam.gserviceaccount.com" --project "$project" \
  --role roles/iam.workloadIdentityUser \
  --member "principalSet://iam.googleapis.com/projects/$number/locations/global/workloadIdentityPools/github/attribute.repository/kevinmyo-code/carwiz"
gh variable set PLAY_WORKLOAD_IDENTITY_PROVIDER --repo kevinmyo-code/carwiz --body "projects/$number/locations/global/workloadIdentityPools/github/providers/carwiz"
gh variable set PLAY_SERVICE_ACCOUNT --repo kevinmyo-code/carwiz --body "otto-play-release@$project.iam.gserviceaccount.com"
```

A provider made before 2026-12-20 lets only `dev` in, so the `release` workflow cannot promote a build. Widen it once:

```
gcloud iam workload-identity-pools providers update-oidc carwiz --project "$project" --location global \
  --workload-identity-pool github \
  --attribute-condition "assertion.repository == 'kevinmyo-code/carwiz' && assertion.ref in ['refs/heads/dev', 'refs/heads/master']"
```

Then, in Play Console, open **Users and permissions**, invite the service account's email, give it access to Otto only, and allow **Release apps to testing tracks**. Nothing else.

## Download the bundle

Each run keeps one artifact, `otto-release-aab-<run number>`, for 30 days. Download it with the run ID that `gh run watch` printed:

```
gh run download <run ID> --repo kevinmyo-code/carwiz --name otto-release-aab-<run number>
```

In the browser, open the run and choose the artifact under **Artifacts**. GitHub delivers it as a zip file that holds `androidApp-release.aab`.

The workflow already released it to internal testing. Upload a bundle by hand only when the workflow cannot reach Google Play: open the app in Play Console, open **Internal testing**, create a release, and add the `.aab` file.

## Closed testing and production access

Otto's Play Console account is a personal account. Google Play lets a personal account created after November 13, 2023 apply for production only after a closed test has run with at least 12 testers opted in for the last 14 days in a row. Internal testing does not count toward that.

Otto has two testing tracks:

- **Internal testing**, for Kevin's own phone. Its tester list is "Otto testers". Every merge to `dev` lands here, reaches testers within minutes, and skips review. A build that arrives while Google reviews something else does not restart that review. Google's API documentation says that it cancels the review, but on 2026-12-21 two builds each arrived in the middle of a store listing review, and both reviews still ended after 9 minutes.
- **Closed testing - Alpha**, for Kevin's friends, in the United States and Singapore. Its tester list is "Otto friends". The `release` workflow fills it on each merge to `master`, and each release on it goes through Google's review. Google's seven reviews of Otto up to 2026-12-22 took 8 to 11 minutes each. Play Console lists them in Submission activity.

A closed test needs the store listing, the app content declarations, and a privacy policy link before it can go to review. [The store listing](play/store-listing.md) and [the data safety answers](play/data-safety.md) hold what was entered in Play Console.

## Make people update

Kevin asked for forced updates on 2026-12-21. The backend holds two build numbers for each phone. Nobody is asked to update until one is set.

| Variable | What a phone on an older build shows |
| --- | --- |
| `ANDROID_MINIMUM_BUILD`, `IOS_MINIMUM_BUILD` | A full screen that says "Update Otto to keep going", with one Update button. The rest of the app is closed. |
| `ANDROID_RECOMMENDED_BUILD`, `IOS_RECOMMENDED_BUILD` | A sheet that says "A new version of Otto is ready", with Update and Not now. Not now keeps it away until a higher build is recommended. |
| `IOS_STORE_URL` | The page that Update opens on the iPhone, on `testflight.apple.com` or `apps.apple.com`. The iPhone numbers need it. |

The Android number is the version code, the last part of a version name such as `0.1.312`. The iPhone number is the run number of the `ios-release` workflow.

To raise the minimum:

1. Check that the new build is live on the track that people use. For friends on Android, that is the closed test, after Google's review.
2. Set the variable, and run the backend deploy on `master`:

	```
	gh variable set ANDROID_MINIMUM_BUILD --repo kevinmyo-code/carwiz --body 312
	gh workflow run deploy-backend.yml --repo kevinmyo-code/carwiz --ref master
	```

3. A phone learns of it the next time someone opens Otto.

To undo it, delete the variable with `gh variable delete ANDROID_MINIMUM_BUILD --repo kevinmyo-code/carwiz` and deploy again. In the browser, the variables are under **Settings**, **Secrets and variables**, **Actions**, **Variables**, and the deploy is under **Actions**, **deploy-backend**.

These rules keep a phone from being locked out:

- A phone that cannot reach the backend, or gets an answer it cannot read, runs as usual.
- An Android phone shows the prompt only when Google Play says it has a newer build for that phone. A minimum above the newest build on a tester's track therefore blocks nobody who is on that newest build. A build that Play did not install, such as a debug APK, is never asked.
- An iPhone cannot ask its store. An iPhone minimum above the newest TestFlight or App Store build blocks everyone below it until you lower it.
- Neither prompt shows during a call or a drive. It comes after.

On Android, Update opens Google Play's own full-screen update, which installs the build and restarts Otto. When Play cannot do that, Update opens Otto's page in the Play Store.

## What is not built yet

- Production on Google Play. Google allows it only after the closed test has had 12 testers opted in for 14 days in a row. Then a production step promotes the same version code with a staged rollout, such as 10%, 50%, then 100%.
- The iPhone steps. They wait for Kevin's Apple Developer Program enrollment. Then each `dev` merge uploads a TestFlight build for the internal group, as `ios-release` does by hand today, and the `release` workflow adds that build to an external group of friends, which Apple reviews. The App Store launch uses a phased release over 7 days.
- A staging backend. A second Lightsail service would cost about $10 to $15 a month, so it waits for real users.

## How the version code is set

The version code is the run number of the `release-aab` workflow, whether a push or a person started it, passed to Gradle as `-Potto.versionCode`. Each new run gets a higher number. Google Play rejects a bundle whose version code it has seen before.

A re-run of a run keeps the old run number. If Google Play already has the bundle from that run, start a new run instead.

A build on a laptop uses `otto.versionCode=1` from `gradle.properties`, unless you pass `-Potto.versionCode=<number>`.

## How the release notes are made

Each release carries "What's new" text in `en-US`, which testers see on Otto's page in the Play Store app. Kevin ruled on 2026-12-21 that the text is for consumers. So it never comes from commit or pull request titles. `tools/release/play_release_notes.py` builds it from the notes in `docs/play/whats-new/`.

A pull request that changes something a person using the Android app can notice adds one file there, named `<YYYY-MM-DD>-<words>.txt`. The file holds one sentence of at most 120 characters that ends with a period. Write it this way:

- Say what the person can do now, or what works better, in words a driver uses. Write "Otto stops talking right away when you cut in.", not "Fix barge-in".
- Leave out class names, protocols, and pull request numbers.
- Leave out the companies behind Otto's voice and answers, as on [the website](../site/README.md#what-the-page-may-say).
- Add no file for a refactor, a test, a tool, a backend change, or a fix that nobody would notice.

The newest date comes first. Google Play allows 500 characters for each language, so older notes drop off, and the text then ends with `- Plus other fixes and improvements.`

- An internal testing build from `release-aab` lists the newest notes that fit, whether or not the build itself added one. Play shows only the newest build's notes, and testers often skip builds.
- A closed test release from `release.yml` lists the notes added since the last release. When there are none, the text is `Small fixes and improvements.` When the last release is not in the history of the commit, it lists the newest notes instead.

CI fails when a file breaks the format. It cannot tell that a pull request forgot its note, so a reviewer checks that.

The run log prints the text.

To see the text on a laptop, run the script, with the commit of the last release for a closed test release:

```
python tools/release/play_release_notes.py
python tools/release/play_release_notes.py --since <commit>
```

## What a release build holds

- The release build holds no vendor key. The app gets 10-minute voice keys from the backend at `OTTO_BACKEND_URL`. Gradle refuses to build a release bundle without `OTTO_BACKEND_URL`.
- Gradle refuses to build a release bundle without the upload key, and it names each missing setting. There is no unsigned release bundle. `./gradlew build` and debug builds need no key.
- R8 is off, so the code is not shrunk or obfuscated. Turn it on only after testing a minified build on a phone, because ONNX Runtime, OkHttp, and kotlinx.serialization need keep rules that nobody has checked yet.

## Build a signed bundle on a laptop

Put the four settings in `local.properties`, which Git ignores. `ANDROID_UPLOAD_KEYSTORE_FILE` takes the absolute path of the keystore, not the base64 text:

```
OTTO_BACKEND_URL=https://<container service public domain>
ANDROID_UPLOAD_KEYSTORE_FILE=/absolute/path/to/otto-upload.jks
ANDROID_UPLOAD_KEYSTORE_PASSWORD=<keystore password>
ANDROID_UPLOAD_KEY_ALIAS=upload
ANDROID_UPLOAD_KEY_PASSWORD=<keystore password>
```

Then run `./gradlew :androidApp:bundleRelease`. The bundle is `androidApp/build/outputs/bundle/release/androidApp-release.aab`. The same names also work as environment variables, which is how the workflow passes them.

Sources:

- Testing requirements for new personal accounts: https://support.google.com/googleplay/android-developer/answer/14151465
- Package names are permanent: https://support.google.com/googleplay/android-developer/answer/9859152
- Play App Signing, the two keys, upload key resets, and key validity: https://developer.android.com/studio/publish/app-signing
- Manual runs: https://docs.github.com/en/actions/how-tos/manage-workflow-runs/manually-run-a-workflow
- Workflow artifacts: https://docs.github.com/en/actions/how-tos/writing-workflows/choosing-what-your-workflow-does/storing-and-sharing-data-from-a-workflow
- Workload identity federation with GitHub Actions: https://github.com/google-github-actions/auth
- Play Developer API edits: https://developers.google.com/android-publisher/edits
- What a commit does to a running review, by the documentation: https://developers.google.com/android-publisher/api-ref/rest/v3/edits/commit
- Release notes limit of 500 characters for each language: https://deku.posstree.com/en/share/google-play/release-notes-character-limit/
