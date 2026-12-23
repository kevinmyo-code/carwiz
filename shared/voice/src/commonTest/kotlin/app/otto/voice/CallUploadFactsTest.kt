package app.otto.voice

import app.otto.model.Fuel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class CallUploadFactsTest {
    private val now = Instant.parse("2026-12-13T09:00:00Z")

    private fun ranFreezeFrame(training: TrainingCopy): PastCall {
        lateinit var past: PastCall
        runTest {
            val parts = OttoCallParts(
                this,
                AudioMode.ChatOnly,
                tools = SavingCarTools(gtiWithACatalystCode, gtiWithACatalystCode, now),
                rounds = listOf(listOf(ModelEvent.ToolCall("read_freeze_frame", emptyMap())), emptyList()),
            )
            val calling = launch { parts.call.run() }
            delay(1_000)
            parts.call.type("What was the car doing when the light came on?")
            delay(2_000)
            calling.cancel()
            past = PastCall.of(parts.call, now, training, appVersion = null)
        }
        return past
    }

    @Test
    fun aCallSentForTrainingCarriesTheCarItStartedOnAndWhatEachToolAnswered() {
        val past = ranFreezeFrame(TrainingCopy.Due)
        assertEquals(CallStartCar(2019, "VOLKSWAGEN", "Golf GTI", 2.0, Fuel.Gasoline, listOf("P0420")), past.startCar)
        val answered = past.toolAnswers.single()
        assertEquals("read_freeze_frame", answered.tool)
        assertTrue(answered.answer.isNotBlank(), "$answered")
        assertTrue(past.log.any { it.line == "tool_answer name=read_freeze_frame chars=${answered.answer.length}" }, past.log.joinToString("\n"))
    }

    @Test
    fun aCallWithheldFromTrainingKeepsNoCarAndNoToolAnswers() {
        val past = ranFreezeFrame(TrainingCopy.Withheld)
        assertNull(past.startCar)
        assertEquals(emptyList(), past.toolAnswers)
    }

    @Test
    fun aCarThatWasNeverScannedHasNoCodesRatherThanNone() {
        val notScanned = CarSnapshot.NotScanned("GTI", gtiWithACatalystCode.setup, gtiWithACatalystCode.id)
        assertNull(CallStartCar.of(notScanned)?.codes)
        assertNull(CallStartCar.of(CarSnapshot.NoCar))
    }
}
