package app.otto.graph

import app.otto.model.Vin
import app.otto.voice.OttoTool
import app.otto.voice.PastCall
import app.otto.voice.PastCallCar
import app.otto.voice.PastCalls
import app.otto.voice.TrainingCopy
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest

class ForgetByVoiceTest {
    @Test
    fun aPastCallIsDeletedInACallAfterAYes() = runTest {
        val phone = CallPhone(this, FakeCar(Vin.parse("19XFC2F59GE000002")!!, "03" to "43010301"))
        phone.graph.callHistory.keep(PastCall(Clock.System.now() - 1.hours, "GTI", 2.minutes, emptyList(), emptyList(), TrainingCopy.Withheld, PastCallCar.NoCar))
        phone.call()
        assertContains(phone.toolAnswer(OttoTool.Forget, "what" to "past_call"), "about the GTI")
        phone.toolAnswer(OttoTool.Forget, "what" to "past_call", "number" to "1")
        assertContains(phone.toolAnswer(OttoTool.Forget, "what" to "past_call", "number" to "1", saying = "Yes."), "Deleted")
        assertEquals(emptyList(), assertIs<PastCalls.Kept>(phone.graph.callHistory.calls.value).calls)
    }
}
