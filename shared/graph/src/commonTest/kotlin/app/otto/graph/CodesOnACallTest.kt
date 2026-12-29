package app.otto.graph

import app.otto.garage.lastClear
import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.voice.CallCard
import app.otto.voice.CardLine
import app.otto.voice.FactTopic
import app.otto.voice.ModelMessage
import app.otto.voice.OttoTool
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class CodesOnACallTest {
    private val gti = CarId("gti")
    private val vin = Vin.parse("2T1BURHE0JC000001")!!

    private suspend fun TestScope.callOn(car: FakeCar): CallPhone {
        val phone = CallPhone(this, car)
        phone.graph.garage.load()
        phone.graph.garage.update { it.add(gti, "GTI", vin).select(gti) }
        phone.graph.start()
        phone.connect()
        phone.call()
        return phone
    }

    private val CallPhone.cards: List<CallCard.Facts> get() = checkNotNull(graph.currentCall.call.value).deck.value.cards.filterIsInstance<CallCard.Facts>()

    @Test
    fun wordsSaidWhileTheCodesAreClearedNeverMakeOttoThinkThatNothingWasSent() = runTest {
        val phone = callOn(FakeCar(vin, "03" to "43010420", "04" to "44", "010D" to "410D00"))
        phone.askForTool(OttoTool.ClearCodes, "Clear my codes.")
        checkNotNull(phone.graph.currentCall.call.value).type("Yes.")
        phone.wait(300.milliseconds)
        phone.ask("Thanks. Did it work?")
        phone.wait(30.seconds)
        val told = phone.ask("So?").conversation.filterIsInstance<ModelMessage.ToolAnswered>().map { it.result }
        assertNotNull(phone.graph.garage.load().car(gti)?.lastClear)
        assertTrue(told.single().startsWith("Sent, but the read after the clear still found P0420"), "$told")
        assertEquals(1, phone.cards.count { it.topic == FactTopic.CodesCleared })
    }

    @Test
    fun aCarWhosePendingCodesCouldNotBeReadIsNotShownAsHavingNone() = runTest {
        val phone = callOn(FakeCar(vin, "07" to "NO DATA", "0A" to "NO DATA"))
        phone.toolAnswer(OttoTool.SaveCarDetails, "make" to "Toyota", "model" to "Corolla", "year" to "2018")
        assertTrue(CardLine.Fact("Trouble codes", "Not fully read") in phone.cards.first().lines, "${phone.cards}")
    }
}
