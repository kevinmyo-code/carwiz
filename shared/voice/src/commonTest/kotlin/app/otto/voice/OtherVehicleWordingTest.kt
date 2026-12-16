package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertTrue

class OtherVehicleWordingTest {
    private val instructions = OttoBrief.instructions(Units.UsCustomary, CarSnapshot.NoCar)

    @Test
    fun theRecordsDisclaimerIsForTheUsersOwnCarOnly() {
        listOf(
            "When the records do not cover a question about the user's own car, you may answer from it, but say so first, " +
                "in words like \"I don't have a record on this for your car, but in general\".",
            "If the records for the user's car are still loading when the user asks about their own car, say you are still " +
                "checking them, not that you cannot check them. If they are not available, say you cannot check them right now.",
        ).forEach { assertTrue(it in instructions, it) }
        assertTrue("When the records do not cover a question or the car" !in instructions, instructions)
    }

    @Test
    fun anotherVehicleGetsAPlainAnswerWithNoWordAboutTheUsersCar() {
        listOf(
            "When the user asks about any other vehicle, answer from general knowledge as you would any car question: cite no " +
                "records or agency data, add no disclaimer about records or recalls, and never preface the answer with the car " +
                "the user drives.",
            "About another vehicle, answer from it with no such preface.",
        ).forEach { assertTrue(it in instructions, it) }
    }
}
