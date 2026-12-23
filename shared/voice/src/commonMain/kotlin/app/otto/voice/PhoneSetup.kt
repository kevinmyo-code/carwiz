package app.otto.voice

interface PhoneSetup {
    val kind: PhoneKind

    suspend fun read(): PhoneState
}

data class PhoneState(
    val appVersion: String,
    val appBuild: Int,
    val systemVersion: String,
    val update: UpdateWaiting,
    val bluetooth: PhoneAccess,
    val bluetoothPower: BluetoothPower,
    val notifications: PhoneAccess,
    val microphone: PhoneAccess,
    val battery: BatteryLimit,
)

enum class PhoneAccess { Allowed, NotAllowed, NotAsked, NotKnown }

enum class BluetoothPower { On, Off, OnWithLocationOff, NotKnown }

enum class BatteryLimit { Unrestricted, Optimized, Restricted, NoSuchSetting, NotKnown }
