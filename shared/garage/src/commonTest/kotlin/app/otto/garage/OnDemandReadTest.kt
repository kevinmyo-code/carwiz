package app.otto.garage

import app.otto.obd.FreezeFrame
import app.otto.obd.MonitorTests
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class OnDemandReadTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val radio = FakeRadio().apply {
        replies = healthyCar + mapOf("020200" to "4202000000", "0600" to "460000000000")
    }
    private val within = 8.seconds

    private fun TestScope.watch() = CarWatch(
        backgroundScope,
        radio,
        SavedGarage(GarageStore(MemoryFile(), KeptCopies())),
        SavedHold(MemoryFile()),
        foreground = MutableStateFlow(true),
        callUp = MutableStateFlow(true),
        now = { Instant.fromEpochMilliseconds(testScheduler.currentTime) },
        time = testScheduler.timeSource,
        newId = { CarId("new") },
    )

    private suspend fun TestScope.connectedWatch(): CarWatch = watch().also { it.scanning.read(obdLink, target = null) }

    @Test
    fun withNoAdapterConnectedTheReadSaysSoWithoutWaiting() = runTest {
        val watch = watch()
        assertEquals(OnDemand.NoAdapter, watch.reads.freezeFrame(within))
        assertEquals(OnDemand.NoAdapter, watch.reads.monitorTests(within))
        assertEquals(0L, testScheduler.currentTime)
    }

    @Test
    fun aConnectedAdapterReadsTheFreezeFrameAndTheMonitorTestsOnTheOpenLink() = runTest {
        val watch = connectedWatch()
        assertEquals(OnDemand.Done(Reading.Read(FreezeFrame.NoneStored)), watch.reads.freezeFrame(within))
        assertEquals(OnDemand.Done(Reading.Read(MonitorTests.NoneSupported)), watch.reads.monitorTests(within))
        assertEquals(1, radio.links.size)
    }

    @Test
    fun aReadThatRunsPastItsLimitTookTooLong() = runTest {
        val watch = connectedWatch()
        radio.links.single().silentOn = setOf("020200")
        val asked = testScheduler.currentTime
        assertEquals(OnDemand.TookTooLong, watch.reads.freezeFrame(2.seconds))
        assertEquals(2.seconds.inWholeMilliseconds, testScheduler.currentTime - asked)
    }

    @Test
    fun aLinkThatDropsDuringTheReadIsLinkLost() = runTest {
        val watch = connectedWatch()
        radio.links.single().dropsOn = "0600"
        assertEquals(OnDemand.LinkLost, watch.reads.monitorTests(within))
    }
}
