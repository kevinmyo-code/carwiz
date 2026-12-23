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
                "in words like \"I can't say for your car in particular, but in general\".",
            "If recalls or complaints are not here yet or not available when the user asks about their own car, follow what " +
                "the lookup result says, and never say the car has no recalls.",
        ).forEach { assertTrue(it in instructions, it) }
        assertTrue("When the records do not cover a question or the car" !in instructions, instructions)
    }

    @Test
    fun anotherVehicleGetsAPlainAnswerWithNoWordAboutTheUsersCar() {
        listOf(
            "When the user asks about any other vehicle, even in a buying question that names none, open with the answer, as you " +
                "would any car question, with a hedge such as \"from what I know\" or \"generally\", and name the vehicles you " +
                "mean. That hedge is enough: never add that this is general knowledge or a different car. Never answer it with " +
                "only a question back. Never name the US safety agency or its data for it, never say what you can't see, and " +
                "never bring up the car the user drives.",
            "About another vehicle, answer from it with no such preface.",
        ).forEach { assertTrue(it in instructions, it) }
    }
}
