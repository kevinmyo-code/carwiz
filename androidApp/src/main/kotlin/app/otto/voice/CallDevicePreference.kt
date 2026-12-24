package app.otto.voice

import android.annotation.SuppressLint
import android.media.AudioDeviceInfo

@SuppressLint("InlinedApi")
internal val bluetoothCallDevices = listOf(
    AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
    AudioDeviceInfo.TYPE_BLE_HEADSET,
    AudioDeviceInfo.TYPE_BLE_SPEAKER,
)

internal val wiredCallDevices = listOf(
    AudioDeviceInfo.TYPE_WIRED_HEADSET,
    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
    AudioDeviceInfo.TYPE_USB_HEADSET,
)

internal const val bluetoothFallback = AudioDeviceInfo.TYPE_BUILTIN_SPEAKER

internal fun preferredDevices(mode: AudioMode): List<Int> = when (mode) {
    AudioMode.Speaker -> listOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)
    AudioMode.Handset -> bluetoothCallDevices + AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
    AudioMode.ChatOnly -> emptyList()
}

@SuppressLint("InlinedApi")
internal fun deviceName(type: Int): String = when (type) {
    AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "bluetooth_sco"
    AudioDeviceInfo.TYPE_BLE_HEADSET -> "ble_headset"
    AudioDeviceInfo.TYPE_BLE_SPEAKER -> "ble_speaker"
    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "speaker"
    AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "earpiece"
    AudioDeviceInfo.TYPE_WIRED_HEADSET -> "wired_headset"
    AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "wired_headphones"
    AudioDeviceInfo.TYPE_USB_HEADSET -> "usb_headset"
    else -> "type_$type"
}
