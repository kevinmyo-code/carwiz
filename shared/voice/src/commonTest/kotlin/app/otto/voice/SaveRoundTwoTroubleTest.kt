package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class SaveRoundTwoTroubleTest {
    private val now = Instant.parse("2026-12-13T09:00:00Z")
    private val gti = CarDetails("VOLKSWAGEN", "Golf GTI", 2019, null, null)
    private val needsOdometerThenEngine = CarSnapshot.NotScanned(
        "GTI",
        CarSetup(gti, odometer = null, gaps = listOf(CriticalGap.Missing(CriticalDetail.Odometer), CriticalGap.Missing(CriticalDetail.Engine))),
        id = CarId("GTI"),
    )
    private val needsEngine = CarSnapshot.NotScanned("GTI", CarSetup(gti, odometer = null, gaps = listOf(CriticalGap.Missing(CriticalDetail.Engine))), id = CarId("GTI"))
    private val saveOdometer = listOf(ModelEvent.ToolCall("save_car_details", mapOf("odometer_miles" to "48200")))
    private val engineQuestion = "What engine does your car have?"

    private fun TestScope.setUpCall(mode: AudioMode = AudioMode.ChatOnly, rounds: List<List<ModelEvent>> = listOf(saveOdometer, emptyList()), firstTokenMs: List<Long> = listOf(350), failingRounds: Map<Int, Exception> = emptyMap()) =
        OttoCallParts(
            this,
            mode,
            car = needsOdometerThenEngine,
            tools = SavingCarTools(needsOdometerThenEngine, needsEngine, now),
            rounds = rounds,
            firstTokenMs = firstTokenMs,
            failingRounds = failingRounds,
        )

    private fun OttoCallParts.reply() = call.transcript.value.last { it.who == Who.Otto }.text

    private fun OttoCallParts.logged(line: String) = assertTrue(log.any { it.endsWith(line) }, log.joinToString("\n"))

    private fun OttoCallParts.noApology() = assertTrue(log.none { "apology_played" in it }, log.joinToString("\n"))

    @Test
    fun anEmptySecondRoundIsStillMarkedEmpty() = runTest {
        val parts = setUpCall()
        val calling = launch { parts.call.run() }
        delay(1_000)
        parts.call.type("48,200")
        delay(3_000)
        calling.cancel()
        assertTrue(parts.log.any { "model_round_empty" in it && "round=2" in it }, parts.log.joinToString("\n"))
        parts.noApology()
    }

    @Test
    fun aSecondRoundThatTimesOutAfterTheLineIsFollowedUpWithNoApology() = runTest {
        val parts = setUpCall(firstTokenMs = listOf(350, 30_000))
        val calling = launch { parts.call.run() }
        delay(1_000)
        parts.call.type("48,200")
        delay(15_000)
        calling.cancel()
        val reply = parts.reply()
        assertTrue("48,200 miles" in reply && reply.endsWith(engineQuestion), reply)
        parts.noApology()
        parts.logged("confirm_fixed tool=save_car_details next=gap_question")
    }

    @Test
    fun aSecondRoundThatFailsAtOnceStillLetsTheWholeLinePlay() = runTest {
        val parts = setUpCall(AudioMode.Speaker, firstTokenMs = listOf(350, 1), failingRounds = mapOf(1 to IllegalStateException("HTTP 503")))
        val calling = launch { parts.call.run() }
        delay(1_000)
        parts.call.type("48,200")
        delay(6_000)
        calling.cancel()
        val spoken = parts.textToSpeech.spoken.joinToString(" ")
        assertTrue("Okay, 48,200 miles it is." in spoken && engineQuestion in spoken, spoken)
        parts.noApology()
        parts.logged("confirm_fixed tool=save_car_details next=gap_question")
    }

    @Test
    fun aHoldDuringTheLineLetsTheSecondRoundFinish() = runTest {
        val parts = setUpCall(AudioMode.Speaker, firstTokenMs = listOf(350, 2_000))
        val calling = launch { parts.call.run() }
        delay(1_000)
        parts.call.type("48,200")
        delay(900)
        parts.holds.value = CallHold.Held(HoldCause.LossTransient)
        delay(3_000)
        parts.holds.value = CallHold.Released
        delay(4_000)
        calling.cancel()
        assertEquals(2, parts.model.asked.size)
        parts.logged("confirm_fixed tool=save_car_details next=gap_question")
        assertTrue(engineQuestion in parts.textToSpeech.spoken.joinToString(" "), parts.textToSpeech.spoken.toString())
    }
}
