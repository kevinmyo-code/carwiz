package app.otto.voice

import app.otto.voice.AckSound.Alright
import app.otto.voice.AckSound.Hmm
import app.otto.voice.AckSound.Mm
import app.otto.voice.AckSound.OhMan
import app.otto.voice.AckSound.Okay
import app.otto.voice.AckSound.Right
import app.otto.voice.AckSound.Ugh
import app.otto.voice.AckSound.Uh
import app.otto.voice.AckSound.Um
import app.otto.voice.AckSound.Well
import app.otto.voice.AckSound.Yeah
import kotlin.test.Test

class AckForDoubtTest {
    @Test
    fun anObjectionToOttoGetsAThoughtAndNeverAYes() = assertAllHear(
        Hmm, Well, Um, Uh,
        said = listOf(
            "But you said the belt was new",
            "Last week you told me it was the left side and now it's the right",
            "No, you said March",
            "Your last answer was the opposite",
            "You gave me the wrong answer",
            "You misdiagnosed it",
            "You never told me that",
            "You never said I couldn't drive it",
            "You didn't tell me to stop driving",
            "You're contradicting yourself",
            "Make up your mind",
            "That's wrong",
            "That's not right",
            "That makes no sense",
            "It can't be the battery, it's two weeks old",
            "I doubt it",
            "I already tried that",
        ),
    )

    @Test
    fun aComplaintAboutOttoHimselfGetsAThoughtAndNoSympathy() = assertAllHear(
        Hmm, Well, Um, Uh,
        said = listOf("You suck at this", "I hate your voice today", "This Otto thing is so annoying", "You're so annoying"),
    )

    @Test
    fun aUserFedUpWithOttoGetsNoSigh() = assertAllHear(
        Okay, Hmm,
        said = listOf("You're not listening to me", "I already told you it's the front left", "That's not what I asked"),
    )

    @Test
    fun whatOttoSaidIsNoObjectionByItself() = assertAllHear(
        Okay, Right, Alright, Yeah,
        said = listOf("You told me about the recall last week", "You already said that", "I did the one you suggested", "You were right"),
    )

    @Test
    fun aFixThatDidNotHelpGetsAThoughtOrSympathy() = assertAllHear(
        Hmm, OhMan, Mm,
        said = listOf(
            "It didn't work",
            "I swapped the coil and nothing changed",
            "I replaced the belt and it still squeals",
            "The noise came right back",
            "The light went off but it came back",
            "That made it worse",
            "I spent two hundred dollars for nothing",
            "Your app crashed on me",
        ),
    )

    @Test
    fun aFixThatHeldGetsNoSympathy() = assertAllHearSomethingOtherThan(
        OhMan, Ugh,
        said = listOf("It still works", "It never came back", "I'm still here", "Let's see if it comes back", "It got better"),
    )
}
