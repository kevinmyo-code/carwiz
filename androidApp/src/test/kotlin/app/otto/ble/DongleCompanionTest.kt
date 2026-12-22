package app.otto.ble

import android.app.Application
import android.app.PendingIntent
import android.companion.AssociationInfo
import android.companion.CompanionDeviceManager
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import app.otto.obd.DebugLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.AssociationInfoBuilder

@RunWith(RobolectricTestRunner::class)
class DongleCompanionTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val manager = context.getSystemService(CompanionDeviceManager::class.java)
    private val asked = mutableListOf<IntentSender>()
    private var skipped = 0
    private val lines = mutableListOf<String>()
    private val log = DebugLog { topic, message -> lines += "${topic.tag} $message" }

    private fun companion(supported: Boolean = true): DongleCompanion {
        shadowOf(context.packageManager).setSystemFeature(PackageManager.FEATURE_COMPANION_DEVICE_SETUP, supported)
        return dongleCompanion(context, log)
    }

    private fun DongleCompanion.ask(address: String = "AA:BB:CC:DD:EE:FF") = ask(address, onAsk = { asked += it }, onSkip = { skipped++ })

    private fun association(id: Int, address: String): AssociationInfo =
        AssociationInfoBuilder.newBuilder().setId(id).setPackageName(context.packageName).setDeviceMacAddress(address).build()

    private val sender: IntentSender get() = PendingIntent.getActivity(context, 0, Intent(), PendingIntent.FLAG_IMMUTABLE).intentSender

    @Test
    @Config(sdk = [30])
    fun aPhoneBeforeAndroid13LetsThePickThroughWithNoDialog() {
        companion().ask()
        assertEquals(1, skipped)
        assertEquals(emptyList(), asked)
    }

    @Test
    fun aPhoneWithoutCompanionSetupLetsThePickThroughWithNoDialog() {
        companion(supported = false).ask()
        assertEquals(1, skipped)
        assertNull(shadowOf(manager).lastAssociationRequest)
    }

    @Test
    fun aDongleAlreadyWatchedIsWatchedAgainWithNoDialog() {
        shadowOf(manager).addAssociation(association(7, "aa:bb:cc:dd:ee:ff"))
        companion().ask("aa:bb:cc:dd:ee:ff")
        assertEquals(1, skipped)
        assertNull(shadowOf(manager).lastAssociationRequest)
        assertTrue(shadowOf(manager).isObservingDevicePresence(7))
    }

    @Test
    fun aNewDongleAsksTheSystemAndShowsItsDialog() {
        companion().ask()
        val answer = assertNotNull(shadowOf(manager).lastAssociationCallback)
        answer.onAssociationPending(sender)
        assertEquals(1, asked.size)
        answer.onFailure("cancelled")
        assertEquals(0, skipped)
    }

    @Test
    fun aRequestTheSystemRefusesBeforeAnyDialogLetsThePickThrough() {
        companion().ask()
        assertNotNull(shadowOf(manager).lastAssociationCallback).onFailure("no companion setup")
        assertEquals(1, skipped)
        assertEquals(emptyList(), asked)
    }

    @Test
    fun anAllowedDongleIsWatchedAndTheOldDongleIsLetGo() {
        shadowOf(manager).addAssociation(association(3, "11:22:33:44:55:66"))
        companion().ask()
        val allowed = association(8, "aa:bb:cc:dd:ee:ff")
        shadowOf(manager).addAssociation(allowed)
        assertNotNull(shadowOf(manager).lastAssociationCallback).onAssociationCreated(allowed)
        assertTrue(shadowOf(manager).isObservingDevicePresence(8))
        assertTrue(manager.myAssociations.none { it.id == 3 }, "${manager.myAssociations}")
        assertTrue("Otto/Ble companion 11:22:33:44:55:66 let go" in lines, lines.joinToString("\n"))
    }

    @Test
    fun onlyTheKeptDongleStaysWatched() {
        shadowOf(manager).addAssociation(association(3, "11:22:33:44:55:66"))
        shadowOf(manager).addAssociation(association(7, "aa:bb:cc:dd:ee:ff"))
        val companion = companion()
        companion.keepOnly("AA:BB:CC:DD:EE:FF")
        assertEquals(listOf(7), manager.myAssociations.map { it.id })
        companion.keepOnly(null)
        assertEquals(emptyList(), manager.myAssociations.map { it.id })
        assertEquals(listOf("Otto/Ble companion 11:22:33:44:55:66 let go", "Otto/Ble companion AA:BB:CC:DD:EE:FF let go"), lines)
    }

    @Test
    @Config(sdk = [30])
    fun aPhoneBeforeAndroid13HasNoDongleToLetGo() = companion().keepOnly(null)
}
