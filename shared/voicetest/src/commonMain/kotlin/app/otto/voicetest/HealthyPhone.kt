package app.otto.voicetest

import app.otto.voice.AdapterLinkSeen
import app.otto.voice.AppCheckup
import app.otto.voice.BatteryLimit
import app.otto.voice.BluetoothPower
import app.otto.voice.LinkNow
import app.otto.voice.PhoneAccess
import app.otto.voice.PhoneKind
import app.otto.voice.PhoneSetup
import app.otto.voice.PhoneState
import app.otto.voice.UpdateWaiting

val healthyPhone = PhoneState(
    appVersion = "0.9.0",
    appBuild = 57,
    systemVersion = "15",
    update = UpdateWaiting.None,
    bluetooth = PhoneAccess.Allowed,
    bluetoothPower = BluetoothPower.On,
    notifications = PhoneAccess.Allowed,
    microphone = PhoneAccess.Allowed,
    battery = BatteryLimit.Unrestricted,
)

class FakePhoneSetup(override val kind: PhoneKind = PhoneKind.Android, private val state: PhoneState = healthyPhone) : PhoneSetup {
    override suspend fun read(): PhoneState = state
}

fun checkup(phone: PhoneSetup = FakePhoneSetup(), link: AdapterLinkSeen = AdapterLinkSeen(LinkNow.NoAdapter, emptyList(), olderForgotten = false)) =
    AppCheckup(phone) { link }
