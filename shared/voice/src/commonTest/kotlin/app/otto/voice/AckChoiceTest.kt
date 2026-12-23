package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class AckChoiceTest {
    private fun assertAllGet(vararg kinds: ClipKind, said: List<String>) {
        assertEquals(said.associateWith { kinds.toList() }, said.associateWith { AckChoice.kindsFor(it) })
    }

    @Test
    fun aTurnWithNothingSaidYetGetsNone() = assertAllGet(said = listOf("", "Um.", "Uh, hmm...", "Mm. Ah."))

    @Test
    fun aCallOutOrSmallTalkGetsNone() = assertAllGet(
        said = listOf("Hello?", "Hey Otto", "You there?", "Hey Otto, can you hear me?", "How are you?", "What's up, Otto?", "Um, good morning.", "Hi, are you still there?"),
    )

    @Test
    fun aCarQuestionThatOpensLikeSmallTalkIsAQuestion() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf("What's up with my battery?", "How are the tires holding up?", "Can you hear that rattle?"),
    )

    @Test
    fun anAskToSayItAgainGetsNone() = assertAllGet(said = listOf("What?", "Sorry?", "Can you say that again?", "I didn't catch that."))

    @Test
    fun aNamedDangerIsNotedNotThoughtOver() = assertAllGet(
        ClipKind.NotedAck,
        said = listOf(
            "There's smoke coming out of the hood, what do I do?",
            "It's overheating on the highway",
            "Um, I smell fumes in the cabin",
            "The oil pressure light came on and it won't start",
        ),
    )

    @Test
    fun aQuestionAboutADangerGetsNoOkaySoItNeverSoundsLikeAYes() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf("Is smoke from the exhaust bad?", "So is it safe to drive?", "The engine is overheating. Can I drive it home?", "Tell me if the brakes are safe"),
    )

    @Test
    fun aRequestIsNoted() = assertAllGet(
        ClipKind.NotedAck,
        said = listOf(
            "Can you check the codes?",
            "Okay, scan it again",
            "Would you please clear that light?",
            "I changed the oil on Sunday. Log it.",
            "Thanks. Can you clear the light?",
            "Could you do a quick scan for me?",
            "Do another scan",
            "Please remind me in March",
        ),
    )

    @Test
    fun aQuestionGetsAThinkingSoundNotAYes() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf(
            "What does P0420 mean",
            "So the light is on now?",
            "Why won't it start?",
            "Can you tell me if it's serious?",
            "Um, explain that to me",
            "Help me find the leak",
            "Do you think it can wait",
            "The battery reads 12.4 volts. Is that low",
        ),
    )

    @Test
    fun aGoodbyeOrThanksGetsNone() = assertAllGet(said = listOf("Okay thanks a lot", "Alright bye for now", "Thank you so much", "No thanks"))

    @Test
    fun aUserWithMoreToSayIsToldToGoOn() = assertAllGet(
        ClipKind.Ack,
        said = listOf("It shakes at idle and,", "The light came back on, um", "I took it to the shop but", "It only happens when it's cold, so"),
    )

    @Test
    fun aUserFedUpWithOttoGetsNoSigh() = assertAllGet(
        ClipKind.NotedAck,
        said = listOf("You're not listening to me", "I already told you it's the front left", "That's not what I asked"),
    )

    @Test
    fun badNewsAboutTheCarGetsSympathy() = assertAllGet(
        ClipKind.UpsetAck,
        said = listOf(
            "My car won't start this morning",
            "It died on me at a red light",
            "Well, the check engine light came back on",
            "Check engine light is on again",
            "Ugh, I'm so sick of this rattle",
            "Somebody rear-ended me last night",
            "No, it won\u2019t start",
        ),
    )

    @Test
    fun aComplaintAboutOttoGetsNoSympathySound() = assertAllGet(ClipKind.Ack, ClipKind.NotedAck, said = listOf("You suck at this", "I hate your voice today", "This Otto thing is so annoying"))

    @Test
    fun badNewsThatNeverHappenedIsNoBadNews() = assertAllGet(
        ClipKind.Ack,
        ClipKind.NotedAck,
        said = listOf("It's never been in an accident", "It hasn't died since Tuesday", "The thermostat is stuck open"),
    )

    @Test
    fun aNoOrAWordOrTwoIsNotedAndNeverAnsweredWithAYes() = assertAllGet(
        ClipKind.NotedAck,
        said = listOf("No, it's a hybrid", "I don't know the mileage", "Nope, not since the weekend", "Never had it looked at", "Yeah.", "Okay", "Um, two weeks", "P0420."),
    )

    @Test
    fun anythingElseHeTellsOttoGetsEitherAcknowledgement() = assertAllGet(
        ClipKind.Ack,
        ClipKind.NotedAck,
        said = listOf("My check engine light just came on", "The car shakes at idle", "It's a 2015 Civic with 90,000 miles", "It started around last Tuesday"),
    )

    @Test
    fun theSameWordsGetTheSameSoundsEveryTurn() {
        assertEquals(1, List(20) { AckChoice.kindsFor("The car shakes at idle") }.toSet().size)
    }
}
