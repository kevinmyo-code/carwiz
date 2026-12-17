package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AckChoiceTest {
    private class FixedRandom(private val float: Float) : Random() {
        override fun nextBits(bitCount: Int): Int = 0

        override fun nextFloat(): Float = float
    }

    private val keepsAcking = FixedRandom(0.99f)
    private val skipsAfterAnAck = FixedRandom(0.0f)

    @Test
    fun aStatementGetsAPlainAcknowledgement() {
        assertEquals(ClipKind.Ack, AckChoice(keepsAcking).kindFor("My check engine light just came on"))
    }

    @Test
    fun aQuestionGetsAThinkingAcknowledgementNotAYes() {
        val choice = AckChoice(keepsAcking)
        assertEquals(ClipKind.QuestionAck, choice.kindFor("What does P0420 mean"))
        assertEquals(ClipKind.QuestionAck, choice.kindFor("Is it safe to drive?"))
        assertEquals(ClipKind.QuestionAck, choice.kindFor("So the light is on now?"))
    }

    @Test
    fun aShortReplyGetsNone() {
        val choice = AckChoice(keepsAcking)
        for (said in listOf("Yes.", "Okay sure", "", "No")) assertEquals(null, choice.kindFor(said), said)
    }

    @Test
    fun aGoodbyeOrThanksGetsNone() {
        val choice = AckChoice(keepsAcking)
        for (said in listOf("Okay thanks a lot", "Alright bye for now", "Thank you so much")) assertEquals(null, choice.kindFor(said), said)
    }

    @Test
    fun aTurnAfterAnAcknowledgedOneMaySkipSoOttoDoesNotAckEveryTurn() {
        val choice = AckChoice(skipsAfterAnAck)
        val kinds = List(6) { choice.kindFor("The car shakes at idle") }
        assertEquals(listOf(ClipKind.Ack, null, ClipKind.Ack, null, ClipKind.Ack, null), kinds)
    }

    @Test
    fun overManyTurnsAboutTwoInThreeAreAcknowledged() {
        val choice = AckChoice(Random(5))
        val acked = List(3_000) { choice.kindFor("The car shakes at idle") }.count { it != null }
        assertTrue(acked in 1_800..2_200, "acked $acked of 3000")
    }
}
