package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DebugLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class RefreshOdometerTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val moose = CarId("moose")
    private val odometerCar = healthyCar + mapOf(
        "0120" to "412000000001",
        "0140" to "414000000001",
        "0160" to "416000000001",
        "0180" to "418000000001",
        "01A0" to "41A004000000",
        "01A6" to "41A600000FB5",
    ) + vinReply(corollaVin)
    private val radio = FakeRadio().apply { replies = odometerCar }
    private val garage = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))
    private val lines = mutableListOf<String>()

    private fun TestScope.watch() = CarWatch(
        backgroundScope,
        radio,
        garage,
        SavedHold(MemoryFile()),
        foreground = MutableStateFlow(true),
        appShown = MutableStateFlow(false),
        callUp = MutableStateFlow(false),
        now = { Instant.fromEpochMilliseconds(testScheduler.currentTime) },
        time = testScheduler.timeSource,
        newId = { CarId("new") },
        decoder = vinNeverDecodes,
        drives = DriveBook(MemoryDriveFiles()),
        log = DebugLog { _, message -> lines += message },
    )

    private suspend fun TestScope.reconnectedTo(replies: Map<String, String>) {
        garage.update { it.add(moose, "Moose", corollaVin) }
        val watch = watch().also { it.scanning.read(obdLink, target = null) }
        radio.replies = replies
        radio.links.single().drop()
        while (radio.links.size < 2 || watch.state.value != LinkState.Connected(obdLink)) testScheduler.advanceTimeBy(100.milliseconds)
        testScheduler.advanceTimeBy(30.seconds)
    }

    private suspend fun fromCar() = garage.load().car(moose)?.odometers?.car

    @Test
    fun anAdapterMovedToACarThatGivesNoVinLeavesTheFirstCarsScansAndReadingAlone() = runTest {
        reconnectedTo(odometerCar + ("0902" to "NO DATA") + ("03" to "4301013300") + ("01A6" to "41A600002710"))
        val moose = garage.load().car(moose)!!
        assertEquals(1, moose.scans.size)
        assertEquals(Instant.fromEpochMilliseconds(0), moose.odometers.car?.at)
        assertTrue(lines.any { "refresh dropped: no garage car takes it" in it }, "$lines")
        assertTrue(lines.none { corollaVin.value in it }, "$lines")
    }

    @Test
    fun aRefreshOfACarThatGivesNoVinFilesItsCodesWithoutItsOdometer() = runTest {
        garage.update { it.add(moose, "Moose") }
        radio.replies = odometerCar + ("0902" to "NO DATA")
        watch().use(obdLink)
        assertEquals(1, garage.load().car(moose)?.scans?.size)
        assertNull(fromCar())
        assertTrue(lines.any { "odometer from the scan not saved for car moose" in it }, "$lines")
    }

    @Test
    fun aRefreshThatReadsTheCarsVinStillSavesItsOdometer() = runTest {
        reconnectedTo(odometerCar + ("01A6" to "41A600002710"))
        assertEquals(621, fromCar()?.miles?.value)
    }
}
