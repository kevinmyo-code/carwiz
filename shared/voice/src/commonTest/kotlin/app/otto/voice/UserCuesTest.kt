package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

class UserCuesTest {
    private val oilAnswered = listOf(
        ModelMessage.UserSaid("How often should I change the oil?"),
        ModelMessage.OttoSaid("Honda's Maintenance Minder usually asks for it every 5,000 to 7,500 miles."),
    )

    private val noValues = LiveBlock("Live data is not available.", null, LiveState.NoAdapter)
    private val coolantNow = LiveBlock("Live values now: coolant 195 °F, 1 s ago.", 1.seconds, LiveState.Sampling(emptyList()))

    private fun read(said: String, before: List<ModelMessage> = oilAnswered, live: LiveBlock = noValues) =
        UserCues.read(said, before, live, gtiClearAfterARepair, AdapterSeen.ConnectedNow("OBDLink CX"))

    @Test
    fun eachRepeatPhraseAsksToHearTheLastAnswerAgain() {
        listOf(
            "Can you say that again?",
            "Say it again please.",
            "Could you repeat that?",
            "Sorry, I didn't catch that.",
            "I didn’t catch that.",
            "I didn't hear you.",
            "I did not hear what you said.",
            "Come again?",
            "Sorry, come again?",
            "Say that one more time.",
            "One more time, please.",
            "What?",
            "Sorry?",
            "Pardon?",
            "Huh?",
            "Sorry, what?",
            "Can you repeat?",
            "Repeat please.",
            "Pardon me?",
            "Excuse me?",
            "What did you say?",
            "What was that?",
            "I couldn't hear you.",
            "I didn't get that.",
            "I didn\u2018t catch that.",
            "I didn\u02BCt catch that.",
        ).forEach { assertEquals(CueRead(UserCue.Repeat, CueSource.Words), read(it), it) }
    }

    @Test
    fun eachFrustratedPhraseReadsAsFrustration() {
        listOf(
            "You're not listening.",
            "You aren't listening to me.",
            "You don't listen.",
            "I already told you it's a Honda.",
            "I told you already.",
            "That's not what I asked.",
            "That is not what I said.",
            "This isn't working.",
            "This is not working.",
            "Oh, forget it.",
            "Never mind, forget it.",
            "You're not listening, damn it.",
            "Youre not listening.",
            "You arent listening.",
            "That's not what I meant.",
        ).forEach { assertEquals(CueRead(UserCue.Frustrated, CueSource.Words), read(it), it) }
    }

    @Test
    fun swearingAloneIsItsOwnCue() {
        listOf(
            "What the fuck is that?",
            "This is fucking useless.",
            "Oh shit, really?",
            "That's bullshit.",
            "Damn it, Otto.",
            "Dammit.",
            "Goddamn it.",
            "WTF.",
            "Bloody hell.",
            "Oh shit, the oil light is flashing on the highway.",
        ).forEach { assertEquals(CueRead(UserCue.Swearing, CueSource.Words), read(it), it) }
    }

    @Test
    fun aRepeatWithSwearingIsARepeat() {
        assertEquals(CueRead(UserCue.Repeat, CueSource.Words), read("Say that again, damn it."))
    }

    @Test
    fun aFrustratedPhraseWinsOverARepeatPhraseInTheSameTurn() {
        assertEquals(CueRead(UserCue.Frustrated, CueSource.Words), read("What? You're not listening."))
    }

    @Test
    fun aSecondRepeatInARowReadsAsFrustration() {
        val once = oilAnswered + listOf(ModelMessage.UserSaid("Say that again?"), ModelMessage.OttoSaid("Sure, again: about every 6,000 miles."))
        assertEquals(CueRead(UserCue.Frustrated, CueSource.History), read("What?", once))
    }

    @Test
    fun aRepeatAfterAnOrdinaryTurnIsOnlyARepeat() {
        val twice = oilAnswered + listOf(ModelMessage.UserSaid("Say that again?"), ModelMessage.OttoSaid("Sure, about every 6,000 miles."), ModelMessage.UserSaid("And the filter?"), ModelMessage.OttoSaid("Change it with the oil."))
        assertEquals(CueRead(UserCue.Repeat, CueSource.Words), read("Sorry?", twice))
    }

    @Test
    fun theSameQuestionAskedAgainRightAfterOttoAnsweredItReadsAsFrustration() {
        assertEquals(CueRead(UserCue.Frustrated, CueSource.History), read("how often should I change the oil"))
    }

    @Test
    fun theSameQuestionAskedAgainTwoTurnsLaterStillReadsAsFrustration() {
        val later = oilAnswered + listOf(ModelMessage.UserSaid("Is synthetic okay?"), ModelMessage.OttoSaid("Yes, 0W-20 synthetic."))
        assertEquals(CueRead(UserCue.Frustrated, CueSource.History), read("How often should I change the oil?", later))
    }

    @Test
    fun theSameQuestionThreeTurnsLaterIsAskedFresh() {
        val later = oilAnswered + listOf(
            ModelMessage.UserSaid("Is synthetic okay?"),
            ModelMessage.OttoSaid("Yes, 0W-20 synthetic."),
            ModelMessage.UserSaid("What about the filter?"),
            ModelMessage.OttoSaid("Change it with the oil."),
        )
        assertNull(read("How often should I change the oil?", later))
    }

    @Test
    fun theSameShortAnswerToOttosNextQuestionIsNotAskingAgain() {
        val quickCheck = listOf(
            ModelMessage.OttoSaid("When was your last oil change?"),
            ModelMessage.UserSaid("I have no idea."),
            ModelMessage.OttoSaid("No problem. When were the tires last rotated?"),
        )
        assertEquals(UserCue.ServiceSkipped, read("I have no idea.", quickCheck)?.cue)
        assertNull(read("I don't know.", listOf(ModelMessage.UserSaid("I don't know."), ModelMessage.OttoSaid("Okay, I'll skip it."))))
    }

    @Test
    fun aQuestionOttoNeverAnsweredIsNotAskedAgain() {
        assertNull(read("How often should I change the oil?", listOf(ModelMessage.UserSaid("How often should I change the oil?"))))
    }

    @Test
    fun aRepeatBeforeOttoHasSaidAnythingFallsThroughToTheModel() {
        assertNull(read("What?", emptyList()))
        assertNull(read("Say that again.", listOf(ModelMessage.UserSaid("Hello?"))))
    }

    @Test
    fun aSentenceCloseToACueDoesNotTrigger() {
        listOf(
            "What does P0420 mean?",
            "What's the oil interval?",
            "Sorry, I meant the Civic.",
            "I'm sorry to hear that.",
            "Say, what's the oil interval?",
            "I didn't hear any noise from the engine.",
            "The light came on one more time today.",
            "Will the light come again after I clear it?",
            "My AC isn't working.",
            "It isn't working since the battery died.",
            "I'm not listening to the radio, it's just the engine.",
            "Log it so I don't forget it.",
            "Don't forget it needs a filter too.",
            "I told you about the noise last week, it's back.",
            "Is that what I asked for at the shop?",
            "Repeat the code number for me.",
            "What if the light comes back?",
            "Pardon my French, is the cat bad?",
            "The shift is smooth now.",
            "It shuddered at a stop.",
            "Damn, that's expensive.",
            "Hello?",
            "Thanks.",
            "I didn't hear it click this morning.",
            "I didn't hear that noise today.",
            "The scan didn't catch it.",
            "The reader didn't catch all the codes.",
            "Repeat that scan for me.",
            "What was that noise?",
            "What did you say about the filter?",
            "Excuse me, what's the oil interval?",
            "I read the codes and the light came on one more time.",
        ).forEach { assertNull(read(it), it) }
    }

    @Test
    fun askingForALiveValueAgainIsPollingNotFrustration() {
        val asked = listOf(ModelMessage.UserSaid("What's my coolant temp now?"), ModelMessage.OttoSaid("It's 195 degrees, right where it should be."))
        assertNull(read("What's my coolant temp now?", asked, coolantNow))
    }

    @Test
    fun askingAgainAfterAToolAnsweredIsARetryNotFrustration() {
        val summarize = ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to "30"))
        val asked = listOf(
            ModelMessage.UserSaid("What's my coolant temp now?"),
            ModelMessage.ToolCalled(summarize),
            ModelMessage.ToolAnswered("summarize_live_data", "Live data is not available: the adapter is not connected."),
            ModelMessage.OttoSaid("I can't reach the adapter."),
        )
        assertNull(read("What's my coolant temp now?", asked))
    }

    @Test
    fun twoRepeatsWithNoOttoWordsBetweenAreOneRepeat() {
        assertEquals(CueRead(UserCue.Repeat, CueSource.Words), read("What?", oilAnswered + ModelMessage.UserSaid("Say that again?")))
        assertNull(read("What?", listOf(ModelMessage.UserSaid("Say that again?"))))
    }
}
