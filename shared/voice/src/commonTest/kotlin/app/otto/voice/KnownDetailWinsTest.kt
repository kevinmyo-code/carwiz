package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class KnownDetailWinsTest {
    private val now = Instant.parse("2026-12-13T09:00:00Z")
    private val makeSaid = CarSnapshot.NotScanned(
        "Honda",
        CarSetup(CarDetails("Honda", null, null, null, null), odometer = null, gaps = listOf(CriticalGap.Missing(CriticalDetail.Model))),
        id = CarId("Honda"),
    )
    private val modelSaid = makeSaid.copy(setup = makeSaid.setup.copy(details = CarDetails("Honda", "Civic", null, null, null), gaps = emptyList()))

    @Test
    fun aNotKnownForADetailAlreadySavedIsNeitherSavedNorSpoken() = runTest {
        val book = RecordingBook()
        val save = ModelEvent.ToolCall("save_car_details", mapOf("model" to "Civic", "not_known" to "make"))
        val parts = OttoCallParts(this, AudioMode.ChatOnly, car = makeSaid, tools = SavingCarTools(makeSaid, modelSaid, now, book), rounds = listOf(listOf(save), emptyList()))
        val calling = launch { parts.call.run() }
        delay(1_000)
        parts.call.type("A Civic.")
        delay(2_000)
        calling.cancel()
        val reply = parts.call.transcript.value.last { it.who == Who.Otto }.text
        assertEquals(listOf(SavedDetails(CarDetails(null, "Civic", null, null, null), null, emptySet())), book.saved)
        assertTrue("make" !in reply.lowercase() && "Civic" in reply, reply)
    }

    @Test
    fun aNotKnownOdometerOverAFreshReadingIsNotSaved() = runTest {
        val reading = OdometerReading(Miles(61_200), now, OdometerSource.Told)
        val withMiles = modelSaid.copy(setup = modelSaid.setup.copy(odometer = OdometerFacts(OdometerReadings.of(reading), now)))
        val book = RecordingBook()
        val save = ModelEvent.ToolCall("save_car_details", mapOf("year" to "2016", "not_known" to "odometer"))
        val parts = OttoCallParts(this, AudioMode.ChatOnly, car = withMiles, tools = SavingCarTools(withMiles, withMiles, now, book), rounds = listOf(listOf(save), emptyList()))
        val calling = launch { parts.call.run() }
        delay(1_000)
        parts.call.type("It's a 2016.")
        delay(2_000)
        calling.cancel()
        assertEquals(listOf(SavedDetails(CarDetails(null, null, 2016, null, null), null, emptySet())), book.saved)
    }
}
