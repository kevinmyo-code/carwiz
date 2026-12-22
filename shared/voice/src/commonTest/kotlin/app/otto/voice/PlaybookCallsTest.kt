package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class PlaybookCallsTest {
    private val codes = listOf(CarCode("P0128", "Coolant thermostat"), CarCode("P0442", "Small vapor leak"))
    private val accord = gtiWithACatalystCode.copy(codes = codes)
    private val named = ModelMessage.OttoSaid("Your Accord has P0128: the engine takes too long to warm up.")

    private fun lookedUp(said: String, vararg before: ModelMessage, car: CarSnapshot = accord, cue: UserCue? = null): List<String?> =
        PlaybookCalls.due(cue, said, before.toList(), car).map { it.arguments["code"] }

    private fun playbook(code: String): Array<ModelMessage> =
        arrayOf(ModelMessage.ToolCalled(ModelEvent.ToolCall("code_playbook", mapOf("code" to code))), ModelMessage.ToolAnswered("code_playbook", "The app's checked playbook for $code."))

    @Test
    fun aQuestionAboutTheCauseOrTheFixOfTheCodeOttoJustNamedLooksItUp() {
        val asked = listOf(
            "What usually causes that?", "What's causing it?", "Why is it doing that?", "How do I fix it?", "How much will that cost me?",
            "What do we do about it?", "What should I do?", "Okay, what now?", "So how do we find what's causing it?",
        )
        assertEquals(asked.associateWith { listOf("P0128") }, asked.associateWith { lookedUp(it, named) })
    }

    @Test
    fun anyOtherWordsAfterACodeAreLeftToTheModel() {
        val said = listOf("Is it safe to keep driving?", "When is my oil change due?", "Thanks.", "Okay, one second.")
        assertEquals(said.associateWith { emptyList() }, said.associateWith { lookedUp(it, named) })
    }

    @Test
    fun onlyTheLastThingOttoSaidCounts() {
        val brakes = ModelMessage.OttoSaid("A squeal when you brake is often worn pads.")
        assertEquals(emptyList(), lookedUp("What causes that?", named, ModelMessage.UserSaid("My brakes squeal too."), brakes))
        assertEquals(listOf("P0128"), lookedUp("What causes that?", ModelMessage.UserSaid("My brakes squeal."), brakes, ModelMessage.UserSaid("And the light?"), named))
    }

    @Test
    fun aReplyInMorePartsCountsAsOne() {
        val before = arrayOf(ModelMessage.UserSaid("Read my car."), named, ModelMessage.OttoSaid("The heater will feel weak too."))
        assertEquals(listOf("P0128"), lookedUp("What causes that?", *before))
        assertEquals(listOf("P0128"), lookedUp("What causes that?", *before, ModelMessage.UserSaid("What causes that?")))
    }

    @Test
    fun aCodeThatTheCarDoesNotHoldIsLeftToTheModel() {
        assertEquals(emptyList(), lookedUp("What causes that?", ModelMessage.OttoSaid("P0500 is a speed sensor code.")))
    }

    @Test
    fun aFriendsCarWorksTheSameWay() {
        val scan = GuestScan(Instant.DISTANT_PAST, null, codes, storedCodesRead = true, emptyList(), StoredFrame.NoneStored, GuestOdometer.NotRead("not read"))
        val guest = CarSnapshot.Guest(GuestCar.NoDetails.scanned(scan))
        assertEquals(listOf("P0442"), lookedUp("What usually causes that?", ModelMessage.OttoSaid("Her Lancer has P 0 4 4 2, a small vapor leak."), car = guest))
    }

    @Test
    fun askingWhatATestShowedLooksUpTheSameCodeAgain() {
        val asked = listOf("What does it show?", "What did you find?", "So what did the test say?", "How does it look?")
        val before = arrayOf(*playbook("P0128"), ModelMessage.OttoSaid("Hold a steady 55 for a minute."))
        assertEquals(asked.associateWith { listOf("P0128") }, asked.associateWith { lookedUp(it, *before) })
        assertEquals(emptyList(), lookedUp("What does it show?", named))
    }

    @Test
    fun wordsWithAnotherMeaningAreLeftToTheModel() {
        assertEquals(emptyList(), lookedUp("What causes that on my friend's car?", named, cue = UserCue.AnotherCarNamed))
        assertEquals(listOf("P0128"), lookedUp("What the hell is causing that?", named, cue = UserCue.Swearing))
    }
}
