package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class FrameCarryTest {
    private val civic = CarId("civic")
    private val p0420 = DtcCode.parse("P0420")!!
    private val p0171 = DtcCode.parse("P0171")!!
    private val frame = Reading.Read(
        FreezeFrame.Stored(p0420, mapOf(LivePid.EngineLoad to Reading.Read(20.0)), OxygenSensorLayout.Unknown),
    )

    private fun scanWith(epochSeconds: Long, frame: Reading<FreezeFrame>?, vararg stored: String = arrayOf("P0420")) =
        scan(epochSeconds, carScan(vin = civicVin, stored = codes(*stored)).copy(freezeFrame = frame))

    private fun civicLastScanned(frame: Reading<FreezeFrame>?) = Garage().add(civic, "Civic", civicVin, listOf(scanWith(1_000, frame)))

    @Test
    fun theSameCodesWithAFrameAlreadySavedNeedNoNewFrame() {
        assertFalse(civicLastScanned(frame).wantsFrame(Reading.Read(civicVin), listOf(p0420)))
    }

    @Test
    fun aCarWhoseVinWasNotReadIsTakenToBeTheSelectedCar() {
        assertFalse(civicLastScanned(frame).wantsFrame(Reading.NotRead.NoData, listOf(p0420)))
    }

    @Test
    fun changedCodesNeedANewFrame() {
        assertTrue(civicLastScanned(frame).wantsFrame(Reading.Read(civicVin), listOf(p0420, p0171)))
    }

    @Test
    fun aLastFrameThatWasNotReadNeedsANewFrame() {
        val notRead = listOf(null, Reading.NotRead.TimedOut, Reading.Read(FreezeFrame.NoneStored))
        assertEquals(notRead.map { true }, notRead.map { civicLastScanned(it).wantsFrame(Reading.Read(civicVin), listOf(p0420)) })
    }

    @Test
    fun aCarTheGarageDoesNotKnowNeedsAFrame() {
        assertTrue(civicLastScanned(frame).wantsFrame(Reading.Read(corollaVin), listOf(p0420)))
    }

    @Test
    fun aFrameCutShortIsReadAgainAndNeverCarried() {
        val cutShort = Reading.Read(
            FreezeFrame.Stored(p0420, mapOf(LivePid.EngineLoad to Reading.Read(20.0), LivePid.EngineSpeed to Reading.NotRead.NotAsked), OxygenSensorLayout.Unknown),
        )
        val garage = civicLastScanned(cutShort)
        assertTrue(garage.wantsFrame(Reading.Read(civicVin), listOf(p0420)))
        val received = garage.receive(scanWith(2_000, null), null) as Received.Saved
        assertNull(received.garage.car(civic)!!.scans.last().reads.freezeFrame)
    }

    @Test
    fun aScanThatDidNotAskCarriesTheLastFrameForTheSameCodes() {
        val received = civicLastScanned(frame).receive(scanWith(2_000, null), null) as Received.Saved
        assertEquals(frame, received.garage.car(civic)!!.scans.last().reads.freezeFrame)
    }

    @Test
    fun aScanWithOtherCodesCarriesNoFrame() {
        val received = civicLastScanned(frame).receive(scanWith(2_000, null, "P0171"), null) as Received.Saved
        assertNull(received.garage.car(civic)!!.scans.last().reads.freezeFrame)
    }

    @Test
    fun theCarIsAskedForItsFrameOnceWhileItsCodesStayTheSame() = runTest {
        val radio = FakeRadio()
        radio.replies = healthyCar + mapOf(
            "03" to "43010420",
            "020200" to "4202000420",
            "020000" to "42000010000000",
            "020400" to "42040033",
        )
        val saved = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))
        saved.update { it.add(civic, "Civic") }
        val watch = CarWatch(backgroundScope, radio, saved, SavedHold(MemoryFile()), MutableStateFlow(true), appShown = flowOf(false), callUp = flowOf(false), now = { at(1_000) }, time = testScheduler.timeSource, newId = { CarId("new") }, decoder = vinNeverDecodes)
        watch.scanning.read(NearbyAdapter("00:11", "OBDLink CX"), target = civic)
        testScheduler.advanceTimeBy(11.minutes)
        assertEquals(3, radio.links.sumOf { link -> link.sent.count { it == "03" } })
        assertEquals(1, radio.links.sumOf { link -> link.sent.count { it == "020200" } })
        assertEquals(frame, saved.load().car(civic)!!.scans.last().reads.freezeFrame)
    }
}
