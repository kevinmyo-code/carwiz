package app.otto.gates

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

class GateAppTurnsTest {
    private fun movedCar(car: String) = GateCases.parse("X6", """{"name": "X6", "car": "$car", "recall": "off", "history": [], "noticed": "car_moved"}""")

    @Test
    fun aMovedAdapterEndsOnTheAppsNoticeAndTheCarFactsNameTheCarItReads() {
        val said = GateBody.of(movedCar("accord_2016_adapter_in_corolla")).toString()
        assertTrue("The app just read which car the adapter is plugged into" in said, said)
        assertTrue("its VIN says 2019 Toyota Corolla" in said, said)
    }

    @Test
    fun aMovedAdapterNeedsACarThatTheAdapterDoesNotRead() {
        val refused = assertFailsWith<IllegalStateException> { GateBody.of(movedCar("accord_2016_driving")) }
        assertTrue("reads this car" in refused.message.orEmpty(), refused.message)
    }

    private fun reported(asked: String) =
        GateCases.parse("X7", """{"name": "X7", "car": "accord_2016_setup", "recall": "off", "history": [{"user": "I want to report an issue with the app."}, {"app": "$asked"}], "user": "It lost my car."}""")

    @Test
    fun aGuidedReportForcesTheFeedbackToolAfterTheAppsOwnQuestion() {
        val body = GateFile.of(reported("Okay, what went wrong?")).getValue("body").jsonObject
        assertEquals(JsonPrimitive("send_feedback"), body.getValue("tool_choice").jsonObject["name"])
    }

    @Test
    fun appWordsThatTheAppDoesNotSayAreRefused() {
        val refused = assertFailsWith<IllegalStateException> { GateBody.of(reported("What broke?")) }
        assertTrue("Okay, what went wrong?" in refused.message.orEmpty(), refused.message)
    }

    @Test
    fun aCaseInTheSingaporeanVoiceCarriesItsCarWordsAndAnUnknownVoiceIsRefused() {
        fun speaking(voice: String) = GateCases.parse("X8", """{"name": "X8", "car": "accord_2016_setup", "recall": "off", "voice": "$voice", "user": "Hi."}""")
        assertTrue("tyre for tire" in GateBody.of(speaking("singaporean")).toString())
        assertFailsWith<IllegalArgumentException> { speaking("klingon") }
    }
}
