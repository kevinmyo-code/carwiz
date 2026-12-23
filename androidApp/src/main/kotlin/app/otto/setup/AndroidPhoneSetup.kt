package app.otto.setup

import android.app.ActivityManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import app.otto.BuildConfig
import app.otto.ble.bluetoothPermissions
import app.otto.ble.grants
import app.otto.ble.locationHidesBluetooth
import app.otto.voice.BatteryLimit
import app.otto.voice.BluetoothPower
import app.otto.voice.PhoneAccess
import app.otto.voice.PhoneKind
import app.otto.voice.PhoneSetup
import app.otto.voice.PhoneState
import app.otto.voice.UpdateWaiting
import app.otto.voice.micAllowed

class AndroidPhoneSetup(private val context: Context, private val update: () -> UpdateWaiting) : PhoneSetup {
    override val kind = PhoneKind.Android

    override suspend fun read() = PhoneState(
        appVersion = BuildConfig.VERSION_NAME,
        appBuild = BuildConfig.VERSION_CODE,
        systemVersion = Build.VERSION.RELEASE,
        update = update(),
        bluetooth = access(context.grants(bluetoothPermissions())),
        bluetoothPower = bluetoothPower(),
        notifications = access(NotificationManagerCompat.from(context).areNotificationsEnabled()),
        microphone = access(context.micAllowed()),
        battery = batteryLimit(),
    )

    private fun access(allowed: Boolean) = if (allowed) PhoneAccess.Allowed else PhoneAccess.NotAllowed

    private fun bluetoothPower(): BluetoothPower {
        val bluetooth = context.getSystemService(BluetoothManager::class.java)?.adapter ?: return BluetoothPower.NotKnown
        return when {
            !bluetooth.isEnabled -> BluetoothPower.Off
            context.locationHidesBluetooth() -> BluetoothPower.OnWithLocationOff
            else -> BluetoothPower.On
        }
    }

    private fun batteryLimit(): BatteryLimit {
        val activities = context.getSystemService(ActivityManager::class.java)
        val power = context.getSystemService(PowerManager::class.java)
        return when {
            activities == null || power == null -> BatteryLimit.NotKnown
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && activities.isBackgroundRestricted -> BatteryLimit.Restricted
            power.isIgnoringBatteryOptimizations(context.packageName) -> BatteryLimit.Unrestricted
            else -> BatteryLimit.Optimized
        }
    }
}
