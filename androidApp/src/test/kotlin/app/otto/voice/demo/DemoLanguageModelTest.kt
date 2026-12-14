package app.otto.voice.demo

import app.otto.model.CarId
import app.otto.voice.AdapterSeen
import app.otto.voice.CarCode
import app.otto.voice.CarSnapshot
import app.otto.voice.ModelEvent
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import app.otto.voice.noIssueRecords
import app.otto.voice.noLiveData
import app.otto.voice.nothingMissing
import app.otto.voice.scannedWithNothingMissing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class DemoLanguageModelTest {
    private val at = Instant.parse("2026-12-11T08:00:00Z")

    private suspend fun answer(car: CarSnapshot): String =
        DemoLanguageModel().stream(ModelRequest(car, AdapterSeen.Never, noIssueRecords, listOf(ModelMessage.UserSaid("Any codes?")), noLiveData, TimeZone.UTC)).toList()
            .joinToString("") { (it as ModelEvent.Text).delta }

    @Test
    fun withNoCarTheDemoInvitesTheUserToSetUpTheFirstCar() = runTest {
        assertEquals(
            "Let's set up your first car. The demo voice cannot save what you tell it, so open the garage and add the car there, then call me about it.",
            answer(CarSnapshot.NoCar),
        )
    }

    @Test
    fun aCarWithNoScanGetsAskedForOne() = runTest {
        assertEquals(
            "I have not seen a scan of the GTI yet. Plug in the adapter and scan it, then ask me again.",
            answer(CarSnapshot.NotScanned("GTI", nothingMissing, id = CarId("GTI"))),
        )
    }

    @Test
    fun ottoReadsEachCodeAndItsMeaningFromTheLastScan() = runTest {
        val scanned = scannedWithNothingMissing(
            "GTI",
            at,
            at,
            listOf(CarCode("P0420", "Catalyst efficiency below threshold, bank 1"), CarCode("P0171", "System too lean, bank 1")),
        )
        assertEquals(
            "The GTI has 2 codes. P0420: Catalyst efficiency below threshold, bank 1. P0171: System too lean, bank 1.",
            answer(scanned),
        )
    }

    @Test
    fun aClearScanThatMissedSomethingSaysWhatItMissed() = runTest {
        assertEquals("The GTI showed no codes at its last scan.", answer(scannedWithNothingMissing("GTI", at, at, emptyList())))
        assertEquals(
            "The GTI showed no codes at its last scan, but that scan could not read the pending codes, readiness monitors.",
            answer(scannedWithNothingMissing("GTI", at, at, emptyList(), listOf("pending codes", "readiness monitors"))),
        )
    }

    @Test
    fun aPhotoTurnGetsTheCannedPhotoLine() = runTest {
        val photo = Photo(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()), PhotoType.Jpeg)
        val conversation = listOf(ModelMessage.UserSaid("Any codes?"), ModelMessage.OttoSaid("One."), ModelMessage.UserShowed(photo))
        val said = DemoLanguageModel().stream(ModelRequest(CarSnapshot.NoCar, AdapterSeen.Never, noIssueRecords, conversation, noLiveData, TimeZone.UTC)).toList().joinToString("") { (it as ModelEvent.Text).delta }
        assertEquals(DemoLanguageModel.PHOTO_LINE, said)
    }
}
