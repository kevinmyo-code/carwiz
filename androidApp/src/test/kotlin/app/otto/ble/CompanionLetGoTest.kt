package app.otto.ble

import android.companion.CompanionDeviceManager
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import app.otto.OttoApplication
import app.otto.RestartedOttoApplication
import app.otto.garage.heldAdapter
import app.otto.runMainUntil
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.AssociationInfoBuilder

class WatchedDongleApplication : RestartedOttoApplication() {
    override fun onCreate() {
        shadowOf(packageManager).setSystemFeature(PackageManager.FEATURE_COMPANION_DEVICE_SETUP, true)
        shadowOf(getSystemService(CompanionDeviceManager::class.java))
            .addAssociation(AssociationInfoBuilder.newBuilder().setId(7).setPackageName(packageName).setDeviceMacAddress(SAVED_DONGLE.lowercase()).build())
        super.onCreate()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(application = WatchedDongleApplication::class)
class CompanionLetGoTest {
    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()
    private val link get() = app.graph.carWatch
    private val watched get() = app.getSystemService(CompanionDeviceManager::class.java).myAssociations.map { it.id }

    private fun awaitTheSavedDongle() = runMainUntil("the saved dongle being read back") { link.state.value.heldAdapter != null }

    @AfterTest
    fun letTheDongleGo() = link.disconnect()

    @Test
    fun disconnectStopsAndroidWatchingForTheDongle() {
        awaitTheSavedDongle()
        assertEquals(listOf(7), watched)
        link.disconnect()
        runMainUntil("the link letting the dongle go") { link.state.value.heldAdapter == null }
        assertEquals(emptyList(), watched)
    }

    @Test
    fun deleteMyDataStopsAndroidWatchingForTheDongleAndLeavesNoAddressInTheLog() {
        awaitTheSavedDongle()
        val deleting = CoroutineScope(Dispatchers.Default).async { app.dataDeletion.delete() }
        runMainUntil("the delete") { deleting.isCompleted }
        assertEquals(emptyList(), watched)
        assertEquals(emptyList(), app.filesDir.resolve("logs").walk().filter { it.isFile }.flatMap { it.readLines() }.filter { RestartedOttoApplication.SAVED_DONGLE in it }.toList())
    }
}
