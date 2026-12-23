package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class AckChoiceTest {
    private fun assertAllGet(vararg kinds: ClipKind, said: List<String>) {
        assertEquals(said.associateWith { kinds.toList() }, said.associateWith { AckChoice.of(it).kinds })
    }

    @Test
    fun aTurnWithNothingSaidYetGetsNone() = assertAllGet(said = listOf("", "Um.", "Uh, hmm...", "Mm. Ah.", "Hm.", "Er, erm..."))

    @Test
    fun someoneHurtOrGoneGetsNoSound() = assertAllGet(
        said = listOf(
            "It was my dad's truck, he passed away in June",
            "My grandma died and left me the Buick",
            "My brother just passed",
            "I'm driving to the hospital",
            "It's the car we took to the funeral",
            "Somebody ran the light and my wife got hurt",
            "I'm hurt, the car rolled",
            "Two people were badly injured in the accident",
            "Can you check it? She's been hurt.",
            "He's died, so it's my car now",
        ),
    )

    @Test
    fun aCarThatDiedIsNoPersonWhoDied() = assertAllGet(
        ClipKind.UpsetAck,
        said = listOf("It died at a light", "My Grand Cherokee died on the highway", "My wife's car died last night"),
    )

    @Test
    fun aCallOutOrSmallTalkGetsNone() = assertAllGet(
        said = listOf("Hello?", "Hey Otto", "You there?", "Hey Otto, can you hear me?", "How are you?", "What's up, Otto?", "Um, good morning.", "Hi, are you still there?", "You hear me?", "Okay, hello?", "Oh hi Otto"),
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
            "The brakes are grinding, how do I stop it?",
            "I smell fumes in here, tell me what to do",
        ),
    )

    @Test
    fun aDangerThatEndsInAYesOrNoQuestionGetsNoOkay() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf(
            "It's overheating, is it safe to drive?",
            "There's smoke under the hood, should I pull over",
            "The brakes squeal; um, does that matter",
            "I smell fumes, so is it bad, man?",
            "The brakes are fine?",
            "It's smoking a little, that's normal, right?",
            "The coolant temp is high, isn't it?",
        ),
    )

    @Test
    fun aTurnThatSpeaksOfDrivingOnNeverGetsASoundLikeAYes() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf(
            "So I can keep driving it.",
            "It's overheating but I can still drive it.",
            "So it's safe.",
            "Then it's okay to take it on the highway",
            "I guess it's all right to wait",
            "I could just drive it home.",
            "Tow it or keep driving",
            "Can you check if it's safe?",
            "The brakes are good to go",
        ),
    )

    @Test
    fun aDangerThatHeCallsFineNeverGetsASoundLikeAYes() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf(
            "It's smoking, that's fine, right",
            "The brakes are grinding, but it's normal.",
            "It ran hot. The coolant temp is okay.",
            "The brakes are fine.",
        ),
    )

    @Test
    fun aCarThatCannotBeDrivenIsNoTalkOfDrivingOn() = assertAllGet(
        ClipKind.NotedAck,
        said = listOf("I can't drive it like this", "We still can't drive the van", "The shop said don't keep it running and you can't drive it"),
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
            "I replaced the hose, can you log it",
            "It was the gas cap, clear the light",
            "Let's scan it again",
            "Go ahead and do the scan",
            "I want you to read the codes",
            "I need you to just save that",
            "No, change the mileage to 90,000",
            "Alright man, will you rescan it?",
            "I mean, can you do another?",
            "You know, can you do a test?",
            "Can you put that in the logbook?",
            "Um, could you just put new wipers on my list?",
        ),
    )

    @Test
    fun aQuestionAboutWhatAnyoneCanDoIsNoRequestOfOtto() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf(
            "Can you run the engine without coolant?",
            "Would you change the fluid at 90,000?",
            "Can you check the oil while it's hot?",
            "Can you clear a code yourself?",
            "Could you read this with a cheap scanner?",
            "Will you do an oil change on a lease?",
            "Can you add oil when the engine is warm",
            "Can you put 5W-30 in it?",
        ),
    )

    @Test
    fun anOrderThatEndsLikeAQuestionIsAQuestion() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf("Change the oil?", "So just clear it?", "Stop at the next exit?", "Is it bad if I skip it, change it in March"),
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
            "Right, actually, what is that",
            "No, how much is it",
            "Oh, you know, is it the battery",
            "It idles at 600, is that low",
            "The light went off, what does that mean",
        ),
    )

    @Test
    fun aGuessThatWaitsForAYesIsAQuestion() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf(
            "So it's the alternator",
            "So that means the pump is bad.",
            "Okay, so I should replace both",
            "So you're saying it's the sensor",
            "It squeals when it's cold, so it's the belt.",
            "It's the battery, right",
            "That's the same code as before, correct",
            "It only needs oil, huh",
            "The gauge looks low, doesn't it",
        ),
    )

    @Test
    fun aSideOfTheCarOrAnAgreementIsNoGuess() = assertAllGet(
        ClipKind.Ack,
        ClipKind.NotedAck,
        said = listOf("The noise is on the right", "It comes from the front right", "Yeah, I think that's right", "The other one was all right"),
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
            "It's just not starting",
            "The battery is dead",
            "It stalled twice today and keeps dying",
            "The van got towed",
            "I'm stuck at the mall",
            "A truck hit my door",
            "Someone stole the catalytic converter",
            "They broke into it on Friday",
            "I have a flat tire",
            "I think the engine blew up",
            "It blew a fuse again",
            "It failed inspection",
        ),
    )

    @Test
    fun aComplaintAboutOttoGetsNoSympathySound() = assertAllGet(ClipKind.Ack, ClipKind.NotedAck, said = listOf("You suck at this", "I hate your voice today", "This Otto thing is so annoying"))

    @Test
    fun badNewsThatNeverHappenedIsNoBadNews() = assertAllGet(
        ClipKind.Ack,
        ClipKind.NotedAck,
        said = listOf("It's never been in an accident", "It hasn't died since Tuesday", "The thermostat is stuck open", "The battery isn't dead", "That fuse is not blown", "The rattle died down"),
    )

    @Test
    fun aTroubleThatHeFixedGetsNoSympathy() = assertAllGet(
        ClipKind.Ack,
        ClipKind.NotedAck,
        said = listOf("I replaced the dead battery on Sunday", "My neighbor fixed the flat tire", "I swapped out that blown fuse"),
    )

    @Test
    fun aPartThatHeReplacedAndThatStillFailsIsBadNews() = assertAllGet(
        ClipKind.UpsetAck,
        said = listOf("I replaced the battery and it still won't start", "I changed the fuse and then it blew up"),
    )

    @Test
    fun swearingAloneIsNoBadNews() = assertAllGet(ClipKind.Ack, ClipKind.NotedAck, said = listOf("Damn, that was quick", "Holy crap, this thing is smart"))

    @Test
    fun aNoOrAWordOrTwoIsNotedAndNeverAnsweredWithAYes() = assertAllGet(
        ClipKind.NotedAck,
        said = listOf("No, it's a hybrid", "I don't know the mileage", "Nope, not since the weekend", "Never had it looked at", "Oh, no, it's still the old one", "Actually, I don't have a garage", "Yeah.", "Okay", "Um, two weeks", "P0420."),
    )

    @Test
    fun anythingElseHeTellsOttoGetsEitherAcknowledgement() = assertAllGet(
        ClipKind.Ack,
        ClipKind.NotedAck,
        said = listOf("My check engine light just came on", "The car shakes at idle", "It's a 2015 Civic with 90,000 miles", "It started around last Tuesday"),
    )

    @Test
    fun theSameWordsGetTheSameSoundsEveryTurn() {
        assertEquals(1, List(20) { AckChoice.of("The car shakes at idle") }.toSet().size)
    }
}
