package app.otto.background

import android.companion.AssociationInfo
import android.companion.CompanionDeviceManager
import android.companion.DevicePresenceEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.AssociationInfoBuilder

@RunWith(RobolectricTestRunner::class)
@Config(application = FakeBackgroundApp::class)
class DongleNearbyServiceTest {
    private val app = RuntimeEnvironment.getApplication() as FakeBackgroundApp
    private val service = Robolectric.buildService(DongleNearbyService::class.java).create().get()
    private val dongle = AssociationInfoBuilder.newBuilder().setId(5).setPackageName(app.packageName).setDeviceMacAddress("aa:bb:cc:dd:ee:ff").build()

    private fun ours(association: AssociationInfo) = shadowOf(app.getSystemService(CompanionDeviceManager::class.java)).addAssociation(association)

    @Test
    fun aDongleThatAppearsIsReportedNearbyByItsAddress() {
        @Suppress("DEPRECATION")
        service.onDeviceAppeared(dongle)
        assertEquals(listOf("AA:BB:CC:DD:EE:FF"), app.nearby)
    }

    @Test
    fun aDongleSeenOverBleOrConnectedIsReportedNearby() {
        ours(dongle)
        service.onDevicePresenceEvent(DevicePresenceEvent(5, DevicePresenceEvent.EVENT_BLE_APPEARED, null))
        service.onDevicePresenceEvent(DevicePresenceEvent(5, DevicePresenceEvent.EVENT_BT_CONNECTED, null))
        assertEquals(listOf("AA:BB:CC:DD:EE:FF", "AA:BB:CC:DD:EE:FF"), app.nearby)
    }

    @Test
    fun aDongleThatLeavesIsNotReportedNearby() {
        ours(dongle)
        service.onDevicePresenceEvent(DevicePresenceEvent(5, DevicePresenceEvent.EVENT_BLE_DISAPPEARED, null))
        assertEquals(emptyList(), app.nearby)
    }

    @Test
    fun anEventForAnAssociationThatIsNotOursIsLoggedAndIgnored() {
        service.onDevicePresenceEvent(DevicePresenceEvent(9, DevicePresenceEvent.EVENT_BLE_APPEARED, null))
        assertEquals(emptyList(), app.nearby)
        assertEquals(listOf("Otto/Ble companion association 9 appeared but is not ours"), app.lines)
    }
}
