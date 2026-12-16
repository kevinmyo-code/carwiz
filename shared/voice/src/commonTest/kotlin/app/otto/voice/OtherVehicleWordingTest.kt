package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertTrue

class OtherVehicleWordingTest {
    private val instructions = OttoBrief.compose(BriefState(CarSnapshot.NoCar, AdapterSeen.Never, Units.UsCustomary)).text

    @Test
    fun theRecordsDisclaimerIsForTheUsersOwnCarOnly() {
        listOf(
            "When the records do not cover a question about the user's own car, you may answer from it, but say so first, " +
                "in words like \"I don't have a record on this for your car, but in general\".",
            "If recalls or complaints are not here yet or not available when the user asks about their own car, follow what " +
                "the lookup result says, and never say the car has no recalls.",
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
