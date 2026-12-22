package app.otto.voice

import app.otto.model.TemperatureUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReplyLengthTest {
    private val question = ModelMessage.UserSaid("What's that rattle?")
    private val frame = ModelMessage.ToolAnswered("read_freeze_frame", "No freeze frame is stored.")
    private val appRan = ModelMessage.AppRan("The app read the car by itself.")
    private val toldSave = ModelMessage.ToolAnswered("save_car_details", "Saved.", told = "Got it, 48,200 miles.")

    private fun consulted(outcome: ToolOutcome) = ModelMessage.ToolAnswered(OttoTool.Consult.toolName, outcome.result)

    private val stillRunning = consulted(ToolOutcome.Told(ToolsBackNotice.STILL_RUNNING))
    private val deeperLook = ConsultReport.of(ConsultReply.Answered("The thermostat is stuck open.", reused = false))

    @Test
    fun aPlainQuestionGetsAShortAnswer() {
        assertEquals(ReplyLength.Short, ReplyLength.of(listOf(question)))
        assertEquals(ReplyLength.Short, ReplyLength.of(listOf(question, ModelMessage.OttoSaid("A heat shield, probably."), ModelMessage.UserSaid("Is it bad?"))))
    }

    @Test
    fun whatAToolOrTheAppAnsweredAfterTheLatestWordsIsTold() {
        assertEquals(ReplyLength.Told, ReplyLength.of(listOf(question, frame)))
        assertEquals(ReplyLength.Told, ReplyLength.of(listOf(question, appRan)))
        assertEquals(ReplyLength.Short, ReplyLength.of(listOf(question, frame, ModelMessage.OttoSaid("Nothing stored."), ModelMessage.UserSaid("Is it bad?"))))
    }

    @Test
    fun aPhotoIsToldAlsoWhenWordsFollowItBeforeOttoAnswered() {
        assertEquals(ReplyLength.Told, ReplyLength.of(listOf(ModelMessage.UserShowed(aCoolantLeak))))
        assertEquals(ReplyLength.Told, ReplyLength.of(listOf(ModelMessage.UserShowed(aCoolantLeak), ModelMessage.UserSaid("You see it?"))))
    }

    @Test
    fun wordsThatAskForMoreGetTheFullAnswer() {
        listOf(
            "Can you explain that?",
            "Give me the details.",
            "I want more detail.",
            "Tell me more.",
            "I'd like to know more about the thermostat.",
            "Walk me through it.",
            "Take me through it step-by-step.",
            "What are the steps?",
            "Go on.",
            "Keep going!",
            "How do I change it?",
            "How would you check it?",
            "How can we tell?",
            "How should I clean it?",
            "Tell me everything.",
            "And the rest of it?",
            "What's the rest?",
            "What\u2019s the rest?",
            "Read me the codes.",
            "Break it down for me.",
        ).forEach { words ->
            assertEquals(ReplyLength.Full, ReplyLength.of(listOf(ModelMessage.UserSaid(words))), words)
            assertEquals(ReplyLength.Full, ReplyLength.of(listOf(ModelMessage.UserSaid(words.lowercase().trimEnd('.', '?', '!')), frame)), words)
        }
    }

    @Test
    fun wordsThatOnlyLookLikeAskingForMoreStayShort() {
        listOf("What's going on with it?", "It made an unexplained noise.", "How does it look?", "I'd like more power.").forEach {
            assertEquals(ReplyLength.Short, ReplyLength.of(listOf(ModelMessage.UserSaid(it))), it)
        }
    }

    @Test
    fun askingForMoreCountsOnlyInTheLatestWords() {
        assertEquals(ReplyLength.Short, ReplyLength.of(listOf(ModelMessage.UserSaid("Walk me through it."), ModelMessage.OttoSaid("Loosen the cap first."), ModelMessage.UserSaid("Done."))))
    }

    @Test
    fun aDeeperLookThatAnsweredGetsTheFullAnswerRightAwayOrFromTheBackground() {
        assertEquals(ReplyLength.Full, ReplyLength.of(listOf(question, consulted(deeperLook))))
        val back = ToolsBackNotice.beforeAnswer(listOf(ToolBack("consult", "look deeper", "GTI", ToolCame.Answer(deeperLook.result))), "GTI")
        assertEquals(ReplyLength.Full, ReplyLength.of(listOf(question, back)))
    }

    @Test
    fun aDeeperLookThatIsNotDoneIsToldAndOneStillRunningHasNoLengthOfItsOwn() {
        assertEquals(ReplyLength.Told, ReplyLength.of(listOf(question, consulted(ConsultReport.of(ConsultReply.DailyCapReached)))))
        assertNull(ReplyLength.of(listOf(question, stillRunning)))
    }

    @Test
    fun aSaveTheAppAlreadyToldHasNoLengthOfItsOwn() {
        assertNull(ReplyLength.of(listOf(question, toldSave)))
        assertNull(ReplyLength.of(listOf(question, toldSave, stillRunning)))
        assertNull(ReplyLength.of(listOf(ModelMessage.UserShowed(aCoolantLeak), toldSave)))
    }

    @Test
    fun aSaveTheAppAlreadyToldBesideAnotherAnswerOrAnAskForMoreKeepsTheirLength() {
        assertEquals(ReplyLength.Told, ReplyLength.of(listOf(question, frame, toldSave)))
        assertEquals(ReplyLength.Told, ReplyLength.of(listOf(question, toldSave, frame)))
        assertEquals(ReplyLength.Told, ReplyLength.of(listOf(question, appRan, toldSave)))
        assertEquals(ReplyLength.Full, ReplyLength.of(listOf(ModelMessage.UserSaid("Explain it."), toldSave)))
        assertEquals(ReplyLength.Full, ReplyLength.of(listOf(question, consulted(deeperLook), toldSave)))
        assertEquals(ReplyLength.Short, ReplyLength.of(listOf(question, toldSave, ModelMessage.UserSaid("Is it bad?"))))
    }

    @Test
    fun aCorrectedClaimHasNoLengthOfItsOwnEvenWhenTheUserAskedForMore() {
        ToolClaim.entries.forEach { claim ->
            assertNull(ReplyLength.of(listOf(question, claim.note)), "$claim")
            assertNull(ReplyLength.of(listOf(ModelMessage.UserSaid("Explain it."), frame, claim.note)), "$claim")
        }
    }

    @Test
    fun whatTheToolAnswersAfterACorrectedClaimDecidesTheLength() {
        assertNull(ReplyLength.of(listOf(question, ToolClaim.Saved.note, toldSave)))
        assertEquals(ReplyLength.Told, ReplyLength.of(listOf(question, ToolClaim.AdapterConnected.note, frame)))
    }

    @Test
    fun aTurnTheAppStartedHasNoLengthOfItsOwn() {
        val drive = ModelMessage.AppNoticed.Drive(listOf(CarAlert.HotEngine(coolant = 243, limit = 239, unit = TemperatureUnit.Fahrenheit)))
        listOf(drive, ModelMessage.AppNoticed.BluetoothAllowed, ModelMessage.AppNoticed.ToolsBack).forEach {
            assertNull(ReplyLength.of(listOf(question, it)), "$it")
            assertNull(ReplyLength.of(listOf(question, it, appRan)), "$it")
        }
    }
}
