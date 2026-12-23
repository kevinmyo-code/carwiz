package app.otto.voice

import app.otto.voice.AckSound.GotIt
import app.otto.voice.AckSound.Gotcha
import app.otto.voice.AckSound.MmHm
import app.otto.voice.AckSound.Okay
import app.otto.voice.AckSound.Right
import app.otto.voice.AckSound.So
import app.otto.voice.AckSound.Uh
import app.otto.voice.AckSound.Um
import app.otto.voice.AckSound.Well
import kotlin.test.Test
import kotlin.test.assertEquals

class AckChoiceTest {
    @Test
    fun aTurnWithNothingSaidYetGetsNone() = assertAllGet(said = listOf("", "Um.", "Uh, hmm...", "Mm. Ah.", "Hm.", "Er, erm..."))

    @Test
    fun aCallOutOrSmallTalkGetsNone() = assertAllGet(
        said = listOf("Hello?", "Hey Otto", "You there?", "Hey Otto, can you hear me?", "How are you?", "What's up, Otto?", "Um, good morning.", "Hi, are you still there?", "You hear me?", "Okay, hello?", "Oh hi Otto", "Hey man", "Good morning Otto, how are you?"),
    )

    @Test
    fun aTurnThatEndsByAskingAfterOttoGetsNone() = assertAllGet(
        said = listOf("I'm good, how are you?", "Not leaking anymore. How's it going?", "It's in the garage now, how about you?", "Doing all right, and yourself?"),
    )

    @Test
    fun aCallOutAfterTheNewsLeavesTheNewsItsSound() {
        assertAllGet(ClipKind.UpsetAck, said = listOf("My car won't start. Hello?", "The battery is dead. You there?"))
        assertAllGet(ClipKind.QuestionAck, said = listOf("Is it the starter? Hello?"))
    }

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
            "I smell gas in the car",
            "I smell petrol in the cabin",
            "There's petrol leaking under the car",
            "I've got a petrol leak",
            "The cabin reeks of gas",
            "It stinks of petrol in here",
            "I think there's smoke coming from the hood",
            "So it's smoking again",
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
    fun aPlanToDriveOnNeverGetsASoundLikeAYes() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf(
            "I'm just gonna drive it home",
            "I'm gonna go ahead and drive it home",
            "Okay, why not just drive it home?",
            "I'm gonna take it on the highway",
            "I'll take it easy and drive it home",
            "I think I can make it home",
            "I've been driving it like that for a week",
            "I have to drive to Denver tomorrow",
            "I'm just gonna keep going",
            "I just need to get home",
            "I'll limp it home",
            "I wanna drive it",
            "I'm gonna run it till Friday",
            "I'm taking it on a road trip tomorrow",
            "I'm not pulling over",
            "It's overheating but I'm almost home",
            "The oil light's on but it runs great",
        ),
    )

    @Test
    fun aPlanThatCouldBurnHimNeverGetsASoundLikeAYes() = assertAllGet(ClipKind.QuestionAck, said = listOf("I'm gonna open the radiator cap", "I'm about to take off the radiator cap"))

    @Test
    fun aPlanThatHeGaveUpIsNoPlanToDriveOn() = assertAllGet(
        ClipKind.UpsetAck,
        said = listOf("I was gonna drive to work and it won't start"),
    )

    @Test
    fun aProblemThatHePlaysDownNeverGetsASoundLikeAYes() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf(
            "So it can wait",
            "It's probably nothing",
            "So I don't need to pull over",
            "I'm gonna ignore it for now",
            "So I'm good",
            "It'll be fine till Friday",
            "The shop said it's fine",
            "It's only a small leak",
            "It's not that bad",
            "I'm not worried about it",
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
            "I smell petrol but it drives fine",
            "It reeks of gas but it drives fine",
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
            "Can you check the codes? It's been acting up.",
            "Is it bad? Just scan it.",
        ),
    )

    @Test
    fun aGoAheadIsNoted() = assertAllGet(
        ClipKind.NotedAck,
        said = listOf("Sure, go ahead", "Yes, please do", "Yeah, why not", "Go for it", "You can send it", "Let him know", "Take a look at the codes", "Could you?"),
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
    fun aQuestionWithADetailAfterItIsStillAQuestion() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf(
            "Can I make it home? It's like ten miles.",
            "Can it wait? I get paid Friday.",
            "Should I pull over? I'm on the freeway.",
            "Is it the battery? It's four years old.",
            "How do I reset it? I've got the book here.",
        ),
    )

    @Test
    fun aQuestionInsideARunOfWordsIsStillAQuestion() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf("it's leaking coolant will it make it to the shop", "the oil light came on do I need to pull over", "my car is shaking is that bad", "I got a P0420 what does that mean"),
    )

    @Test
    fun aQuestionThatHeAsksInASentenceIsAQuestion() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf(
            "I'm wondering if I should stop",
            "I'm not sure if I should pull over",
            "I need to know if it can wait till Friday",
            "Just tell me if it can wait",
            "I was wondering how often I should change the oil",
        ),
    )

    @Test
    fun wordsThatOnlyTurnAroundLikeAQuestionAreNone() = assertAllHearSomethingOtherThan(
        So, Well, Um, Uh,
        said = listOf("The problem is that it shakes", "There is this noise when I turn", "It does it when it's cold", "If I could I would"),
    )

    @Test
    fun aReplyThatOnlyOpensLikeAQuestionIsNone() {
        assertAllGet(ClipKind.NotedAck, said = listOf("Will do", "Leave it", "No rush, I can wait"))
        assertAllHearSomethingOtherThan(
            So, Well, Um, Uh,
            said = listOf(
                "Did that already",
                "Did everything on the list",
                "Which I did twice",
                "Which was the cheap one",
                "What he told me was two weeks",
                "Let me see if it starts",
                "I'm good to go, it's plugged in",
                "That'll be fine",
                "I can wait",
                "Yep, that sounds right",
                "What a mess",
            ),
        )
    }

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
    fun aGuessReachesOnlyToTheEndOfItsSentence() = assertAllHearSomethingOtherThan(
        So, Well, Um, Uh,
        said = listOf("Something rattles, I guess. It's my lunch box.", "The left one, I think. It's the old tire."),
    )

    @Test
    fun aGuessAtTheCauseGetsAThinkingSoundNotAYes() = assertAllGet(
        ClipKind.QuestionAck,
        said = listOf(
            "I think it's the starter",
            "Must be the alternator",
            "I bet it's the battery",
            "It's probably the fuel pump",
            "My buddy said it's the transmission",
            "I think it's a bad sensor",
            "I think it's the brakes",
            "My mechanic says I need new rotors",
            "They told me it's gonna be three thousand dollars",
        ),
    )

    @Test
    fun aFactAboutTheCarIsNoGuessAtTheCause() = assertAllGet(
        ClipKind.Ack,
        ClipKind.NotedAck,
        said = listOf("I think it's a 2015", "I think it's the V6", "I think it's the front left", "I think it's a hybrid"),
    )

    @Test
    fun aSideOfTheCarOrAnAgreementIsNoGuess() = assertAllHearSomethingOtherThan(
        So, Well, Um, Uh,
        said = listOf("The noise is on the right", "It comes from the front right", "Yeah, I think that's right", "The other one was all right", "It's worse when I turn right"),
    )

    @Test
    fun aGoodbyeOrThanksGetsNone() = assertAllGet(said = listOf("Okay thanks a lot", "Alright bye for now", "Thank you so much", "No thanks"))

    @Test
    fun aUserWithMoreToSayIsToldToGoOn() = assertAllGet(
        ClipKind.Ack,
        said = listOf("It shakes at idle and,", "The light came back on, um", "I took it to the shop but", "It only happens when it's cold, so"),
    )

    @Test
    fun anOpinionThatEndsInSoIsWhole() = assertAllGet(
        ClipKind.Ack,
        ClipKind.NotedAck,
        said = listOf("I think so", "I guess so", "If you say so"),
    )

    @Test
    fun aNoOrAWordOrTwoIsNotedAndNeverAnsweredWithAYes() = assertAllGet(
        ClipKind.NotedAck,
        said = listOf("No, it's a hybrid", "I don't know the mileage", "Nope, not since the weekend", "Never had it looked at", "Oh, no, it's still the old one", "Actually, I don't have a garage", "Yeah.", "Okay", "Um, two weeks", "P0420.", "I don't think so", "It isn't", "There's none"),
    )

    @Test
    fun aPlainFactIsAcknowledged() = assertAllHear(
        Okay, GotIt, MmHm, Gotcha, Right,
        said = listOf("That's good to know", "It's a 2015 Civic with 90,000 miles", "It started around last Tuesday", "I put in a new cabin filter"),
    )

    @Test
    fun theSameWordsGetTheSameSoundsEveryTurn() {
        assertEquals(1, List(20) { AckChoice.of("The car shakes at idle") }.toSet().size)
    }
}
