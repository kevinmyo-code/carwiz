# What moves to a new iPhone

The iPhone app keeps its past calls, Otto's notes, and its drive recordings in folders under Application Support marked with `NSURLIsExcludedFromBackupKey` (`shared/ios/src/iosMain/kotlin/app/otto/ios/PhoneFolder.kt`). Its garage folder is not marked, so it is backed up like the rest of Application Support, as Android backs up the garage. It keeps the **Remember between calls** switch in `NSUserDefaults` (`DefaultsRemembers.kt`), and the install token in the keychain with `kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly` (`iosApp/Otto/Platform/KeychainTokenStore.swift`). This note says what Apple documents about each of the three when a user moves to a new iPhone or restores one. It uses only Apple sources. Each source was read on 2026-12-16.

## The answer

| Path | Excluded files | User defaults | Keychain item, `ThisDeviceOnly` | Source |
| --- | --- | --- | --- | --- |
| iCloud backup, restored to a new iPhone | Left out of the backup | In the backup, so restored | Not present on the new iPhone | [1], [2], [3], [4] |
| Computer backup, not encrypted, restored to a new iPhone | Left out of the backup | In the backup, so restored | Not present. No keychain item moves without a backup password. | [1], [2], [3], [5] |
| Computer backup, encrypted, restored to a new iPhone | Not stated by Apple. The archived guide [2] says the key excludes files from iTunes backups, and names neither encrypted nor unencrypted ones. | In the backup, so restored | Not present. The item stays wrapped with a key that only the old iPhone has. | [1], [2], [3], [5] |
| Any backup, restored to the same iPhone | Left out of the backup | Restored | Restored | [1], [3], [5] |
| Quick Start, "transfer directly from your previous device" | Apple's documentation does not say | Apple's documentation does not say | Apple's documentation does not say. An Apple DTS engineer says keychain items do move and that `ThisDeviceOnly` is "less strict than the name might imply", but he has not tested it. | [6], [7] |

Quick Start can also restore from iCloud instead. That choice is an iCloud backup restore, so the first row applies.

`isExcludedFromBackup` is guidance, not a guarantee. Apple says so in [1]: "it's not a mechanism to guarantee those items never appear in a backup or on a restored device."

## Not stated by Apple

- Whether Quick Start's direct transfer copies files marked `isExcludedFromBackup`.
- Whether Quick Start's direct transfer copies `NSUserDefaults`.
- Whether Quick Start's direct transfer copies a `ThisDeviceOnly` keychain item in a form that the new iPhone can read. A DTS engineer said keychain items migrate in Quick Start, and that he has not tested the `ThisDeviceOnly` case [7].
- Whether an encrypted computer backup treats `isExcludedFromBackup` differently from an unencrypted one. No Apple page found here makes the distinction.
- Whether a keychain item outlives deleting the app. A DTS engineer says it does today, and that the keychain documentation "has never specified what would happen in this case" [8].

To settle the Quick Start rows, test them on two iPhones: write a call and the token on the old iPhone, move with **Transfer from iPhone**, and check the new iPhone.

## Quotes

### Excluded files

[1] [Optimizing your app's data for iCloud backup](https://developer.apple.com/documentation/foundation/optimizing-your-app-s-data-for-icloud-backup), read 2026-12-16:

> If your app creates nonpurgeable data that isn't appropriate for backup, you can indicate which files and directories the system can exclude by setting their isExcludedFromBackup resource value to true.

> Because certain file operations can reset resource values, make sure you set an excluded file's resource values each time you save it.

> The isExcludedFromBackup resource value exists only to provide guidance to the system about which files and directories it can exclude; it's not a mechanism to guarantee those items never appear in a backup or on a restored device.

> To indicate the system can exclude a group of related files from iCloud Backup, move those files into a directory and update the directory's isExcludedFromBackup resource value.

[2] [File System Programming Guide, File System Basics](https://developer.apple.com/library/archive/documentation/FileManagement/Conceptual/FileSystemProgrammingGuide/FileSystemOverview/FileSystemOverview.html), archived, read 2026-12-16:

> The contents of the Library directory (with the exception of the Caches subdirectory) are backed up by iTunes and iCloud.

> Remember that files in Documents/ and Application Support/ are backed up by default. You can exclude files from the backup by calling -[NSURL setResourceValue:forKey:error:] using the NSURLIsExcludedFromBackupKey key.

The [`isExcludedFromBackup` reference](https://developer.apple.com/documentation/foundation/urlresourcevalues/isexcludedfrombackup), read 2026-12-16, says "True if resource should be excluded from backups, false otherwise." It names no kind of backup.

### User defaults

[3] [`UserDefaults`](https://developer.apple.com/documentation/foundation/userdefaults), read 2026-12-16:

> With the exception of managed devices in educational institutions, the system stores defaults locally on the current device. [...] When someone backs up their device, the system includes any persistent defaults databases in the backup data.

### Keychain items marked this device only

[4] [`kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly`](https://developer.apple.com/documentation/security/ksecattraccessibleafterfirstunlockthisdeviceonly), read 2026-12-16:

> Items with this attribute do not migrate to a new device. Thus, after restoring from a backup of a different device, these items will not be present.

[Restricting keychain item accessibility](https://developer.apple.com/documentation/security/restricting-keychain-item-accessibility), read 2026-12-16:

> If the attribute ends with the string `ThisDeviceOnly`, the item can be restored to the same device that created a backup, but it isn't migrated when restoring another device's backup data.

[5] Apple Platform Security, [Keybags for Data Protection](https://support.apple.com/guide/security/keybags-for-data-protection-sec6483d5760/web), read 2026-12-16:

> As explained, nonmigratory keychain items remain wrapped with the UID-derived key, allowing them to be restored to the device they were originally backed up from but rendering them inaccessible on a different device.

> If a user chooses not to encrypt the backup, the files aren't encrypted regardless of their Data Protection class but the keychain remains protected with a UID-derived key. This is why keychain items migrate to a new device only if a backup password is set.

Apple Platform Security, [Keychain data protection](https://support.apple.com/guide/security/keychain-data-protection-secb0694df1a/web), read 2026-12-16:

> Other keychain classes have a "This device only" counterpart, which is always protected with the UID when being copied from the device during a backup, rendering it useless if it's restored to a different device.

Apple Platform Security, [iCloud Backup security](https://support.apple.com/guide/security/icloud-backup-security-sec2c21e7f49/web), read 2026-12-16:

> iCloud Backup is also used to back up the local device keychain, encrypted with a key derived from the Secure Enclave UID root cryptographic key of the device. [...] This allows the database to be restored only to the same device from which it originated, and it means no one else, including Apple, can read it.

### Quick Start

[6] [Use Quick Start to transfer data to a new iPhone or iPad](https://support.apple.com/en-us/102659), read 2026-12-16. The page lists no kinds of data. The closest statements are these:

> If you download from iCloud, your apps and data download in the background so that you can start using your new device right away.

> If you transfer directly from your previous device, you'll need to wait for the transfer to complete on both devices before you can use them.

[7] Quinn "The Eskimo!", Apple DTS Engineer, [Clone Device Detection](https://developer.apple.com/forums/thread/809943), December 2025, read 2026-12-16:

> If you store information in the keychain then, yes, it'll be migrated during the Quick Start process. There's no specific API to prevent that [2].

> [2] You might think that the `ThisDeviceOnly` constants would help, but those are less strict than the name might imply. I've never got around to testing the Quick Start side of this [...]

### Deleting the app

[8] Quinn "The Eskimo!", Apple DTS Engineer, [thread 36442, accepted answer](https://developer.apple.com/forums/thread/36442?answerId=281900022#281900022), read 2026-12-16:

> All versions of iOS prior to 10.3 beta preserve keychain items when an app is deleted.
>
> **IMPORTANT** This was most definitely an implementation detail of the original iOS keychain. Our keychain documentation has never specified what would happen in this case.

In the 2025 answer in [7], the same engineer says the item is still kept: "While that's currently true, it's not considered part of the API contract."

## Not Apple

[Questions about isExcludedFromBackup option and device migration](https://developer.apple.com/forums/thread/749467), on Apple's forums, asks the Quick Start question for excluded files. Read on 2026-12-16, it has no answer from Apple staff. Its original post says that excluded files are not copied in a migration, but that post is by a developer and gives no evidence.
