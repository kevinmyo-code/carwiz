package app.otto.background

import android.companion.AssociationInfo
import android.companion.CompanionDeviceManager
import android.companion.CompanionDeviceService
import android.companion.DevicePresenceEvent
import android.os.Build
import androidx.annotation.RequiresApi
import app.otto.ble.dongle
import app.otto.obd.LogTopic

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
class DongleNearbyService : CompanionDeviceService() {
    private val controls by lazy { (application as BackgroundHost).background }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onDeviceAppeared(associationInfo: AssociationInfo) = seen(associationInfo)

    @RequiresApi(Build.VERSION_CODES.BAKLAVA)
    override fun onDevicePresenceEvent(event: DevicePresenceEvent) {
        when (event.event) {
            DevicePresenceEvent.EVENT_BLE_APPEARED, DevicePresenceEvent.EVENT_BT_CONNECTED -> Unit
            else -> return
        }
        val association = getSystemService(CompanionDeviceManager::class.java).myAssociations.firstOrNull { it.id == event.associationId }
        if (association == null) return controls.log.write(LogTopic.Ble, "companion association ${event.associationId} appeared but is not ours")
        seen(association)
    }

    private fun seen(association: AssociationInfo) {
        val dongle = association.dongle ?: return controls.log.write(LogTopic.Ble, "companion association ${association.id} appeared with no address")
        controls.log.write(LogTopic.Ble, "companion $dongle appeared")
        controls.adapterNearby(dongle)
    }
}
