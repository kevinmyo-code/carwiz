package app.otto.ios

import app.otto.garage.RadioPermission
import app.otto.garage.RadioPower
import app.otto.voice.BatteryLimit
import app.otto.voice.BluetoothPower
import app.otto.voice.PhoneAccess
import app.otto.voice.PhoneKind
import app.otto.voice.PhoneSetup
import app.otto.voice.PhoneState
import app.otto.voice.UpdateWaiting
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.seconds
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import platform.AVFAudio.AVAudioApplication
import platform.AVFAudio.AVAudioApplicationRecordPermissionDenied
import platform.AVFAudio.AVAudioApplicationRecordPermissionGranted
import platform.AVFAudio.AVAudioApplicationRecordPermissionUndetermined
import platform.Foundation.NSProcessInfo
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusDenied
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNUserNotificationCenter

internal class IphoneSetup(private val radio: CoreBluetoothRadio, private val update: () -> UpdateWaiting) : PhoneSetup {
    override val kind = PhoneKind.Iphone

    override suspend fun read() = PhoneState(
        appVersion = AppBundle.version,
        appBuild = AppBundle.build,
        systemVersion = systemVersion(),
        update = update(),
        bluetooth = bluetooth(radio.permission()),
        bluetoothPower = bluetoothPower(radio.power),
        notifications = withTimeoutOrNull(NOTIFICATIONS_WITHIN) { notifications() } ?: PhoneAccess.NotKnown,
        microphone = microphone(),
        battery = BatteryLimit.NoSuchSetting,
    )

    @OptIn(ExperimentalForeignApi::class)
    private fun systemVersion(): String = NSProcessInfo.processInfo.operatingSystemVersion.useContents { "$majorVersion.$minorVersion" }

    private fun bluetooth(permission: RadioPermission): PhoneAccess = when (permission) {
        RadioPermission.Allowed -> PhoneAccess.Allowed
        RadioPermission.Refused -> PhoneAccess.NotAllowed
        RadioPermission.NotAsked -> PhoneAccess.NotAsked
    }

    private fun bluetoothPower(power: RadioPower): BluetoothPower = when (power) {
        RadioPower.On -> BluetoothPower.On
        RadioPower.Off -> BluetoothPower.Off
        RadioPower.Settling -> BluetoothPower.NotKnown
    }

    private fun microphone(): PhoneAccess = when (AVAudioApplication.sharedInstance.recordPermission) {
        AVAudioApplicationRecordPermissionGranted -> PhoneAccess.Allowed
        AVAudioApplicationRecordPermissionDenied -> PhoneAccess.NotAllowed
        AVAudioApplicationRecordPermissionUndetermined -> PhoneAccess.NotAsked
        else -> PhoneAccess.NotKnown
    }

    private suspend fun notifications(): PhoneAccess = suspendCancellableCoroutine { waiting ->
        UNUserNotificationCenter.currentNotificationCenter().getNotificationSettingsWithCompletionHandler { settings ->
            waiting.resume(
                when (settings?.authorizationStatus) {
                    UNAuthorizationStatusAuthorized, UNAuthorizationStatusProvisional, UNAuthorizationStatusEphemeral -> PhoneAccess.Allowed
                    UNAuthorizationStatusDenied -> PhoneAccess.NotAllowed
                    UNAuthorizationStatusNotDetermined -> PhoneAccess.NotAsked
                    else -> PhoneAccess.NotKnown
                },
            )
        }
    }

    private companion object {
        val NOTIFICATIONS_WITHIN = 2.seconds
    }
}
