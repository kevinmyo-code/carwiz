package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class DoubledOpenerTest {
    private fun after(sound: String, vararg heard: Pair<String, String>, kind: ClipKind = ClipKind.NotedAck) {
        val opener = DoubledOpener(QuickSound(kind, Clip("sound", sound)))
        assertEquals(heard.toMap(), heard.associate { (written, _) -> written to opener.cutFrom(written) })
    }

    @Test
    fun anOpenerWithItsPunctuationGoes() = after(
        "Mm-hm.",
        "Okay, the big thing is P0420." to "the big thing is P0420.",
        "Alright! Clear it first." to "Clear it first.",
        "All right, clear it first." to "clear it first.",
        "Hmm... it could be the coil." to "it could be the coil.",
        "Well\u2026 it could be the coil." to "it could be the coil.",
        "Okay \u2014 it could be the coil." to "it could be the coil.",
        "Okay\u2014it could be the coil." to "it could be the coil.",
        "Hmm - it could be the coil." to "it could be the coil.",
        "Uh-oh, it could be the coil." to "Uh-oh, it could be the coil.",
    )

    @Test
    fun anOpenerRightBeforeAFreshStartGoesWithoutPunctuationToo() = after(
        "Okay.",
        "Okay good, that rules out the pads." to "good, that rules out the pads.",
        "Alright cool. Plug it in." to "cool. Plug it in.",
        "Okay let's look at it." to "let's look at it.",
        "Okay let me see." to "let me see.",
        "Okay nice, that helps." to "nice, that helps.",
        "Okay yeah, that's the belt." to "yeah, that's the belt.",
        "Okay wait, which side is it on?" to "wait, which side is it on?",
        "Well yeah, I'd do it soon." to "yeah, I'd do it soon.",
    )

    @Test
    fun severalInARowAllGo() = after(
        "Okay.",
        "Oh, okay, got it. Your battery is low." to "Your battery is low.",
        "Um, well, it depends." to "it depends.",
    )

    @Test
    fun aSoThatLeadsOnFromAnotherOpenerGoesWithIt() = after(
        "Okay.",
        "Okay, so the big thing is P0420." to "the big thing is P0420.",
        "Okay so that\u2019s the catalyst." to "that\u2019s the catalyst.",
        "Okay, so far it holds." to "so far it holds.",
        "Alright, so much for that coil." to "so much for that coil.",
        "Okay so quick question, does it click?" to "so quick question, does it click?",
        "Okay so P0171 is a lean code." to "so P0171 is a lean code.",
    )

    @Test
    fun aWordThatBelongsToTheSentenceStays() = after(
        "Okay.",
        "Right now it's at 198." to "Right now it's at 198.",
        "So the light is on." to "So the light is on.",
        "Well done on the brakes." to "Well done on the brakes.",
        "Okay to drive, but check it soon." to "Okay to drive, but check it soon.",
        "Your car is okay, so drive on." to "Your car is okay, so drive on.",
    )

    @Test
    fun aYesOrANoStays() = after(
        "Okay.",
        *listOf("Yeah", "Yep", "Yes", "No", "Nope", "Nah", "Sure", "Ha").map { "$it, it can wait." to "$it, it can wait." }.toTypedArray(),
        "Okay, no, it can't wait." to "no, it can't wait.",
    )

    @Test
    fun anAgreementAfterAThinkingSoundStaysBecauseItCanBeTheAnswer() = listOf("Hmm.", "So,", "Um,").forEach { sound ->
        after(
            sound,
            "Okay, but don't take it far." to "Okay, but don't take it far.",
            "All right, so the light can wait." to "All right, so the light can wait.",
            "Hmm, okay, it can wait." to "okay, it can wait.",
            kind = ClipKind.QuestionAck,
        )
    }

    @Test
    fun aRightStaysBecauseItCanBeTheSideOfTheCar() {
        after("Okay.", "Right. That's bank one." to "Right. That's bank one.")
        after("Hmm.", "Right. That's bank one." to "Right. That's bank one.", kind = ClipKind.QuestionAck)
        after("Right.", "Right, it can wait." to "it can wait.")
    }

    @Test
    fun theSoundsOwnWordsGoEvenWhenTheyAreAYes() {
        after("Yeah.", "Yeah, it can wait." to "it can wait.", "Yes, it can wait." to "Yes, it can wait.")
        after("Mm-hm.", "Mm-hm, it can wait." to "it can wait.")
        after("Uh huh.", "Uh-huh. It can wait." to "It can wait.")
    }

    @Test
    fun aReactionStaysAfterASoundThatCarriedNoFeeling() {
        val kept = listOf("Oh, come on. Does it squeak?", "Oh, that's just the fan.", "Oh no, that's the worst.", "Oh, no, that's the worst.", "Oh man, right before the trip.", "Man, that's rough.", "Ugh, that rattle again.", "Oh no.")
        listOf("Mm-hm.", "Okay.", "Hmm.").forEach { sound -> after(sound, *kept.map { it to it }.toTypedArray()) }
        after("Okay.", "Okay, oh no, that's the worst." to "oh no, that's the worst.", "Okay, oh, not good." to "oh, not good.")
    }

    @Test
    fun aReactionGoesAfterASoundThatCarriedTheFeeling() = listOf("Oh man.", "Ugh.").forEach { sound ->
        after(
            sound,
            "Oh no, that's the worst." to "that's the worst.",
            "Oh man, that's rough." to "that's rough.",
            "Ugh, okay, let me look." to "let me look.",
            "Oh, that's rough." to "that's rough.",
            "Man, that's rough." to "that's rough.",
            "Aw man, that's rough." to "that's rough.",
            "Oh, man. That's rough." to "That's rough.",
            "Ah, man. That's rough." to "That's rough.",
            kind = ClipKind.UpsetAck,
        )
    }

    @Test
    fun aSoRightAfterTheSoundSoGoes() = after(
        "So,",
        "So the light is on." to "the light is on.",
        "So, it depends." to "it depends.",
        "So far it holds." to "So far it holds.",
        "The light is on." to "The light is on.",
    )

    @Test
    fun aFirstPieceMayBeAllOpenerUntilAWordFollowsThatIsNone() {
        val opener = DoubledOpener(QuickSound(ClipKind.Ack, Clip("sound", "Mm-hm.")))
        val pieces = listOf("", "Got", "Got it", "Got it.", "Okay, w", "Oh", "Oh, okay", "Mm-", "All right! So").associateWith { true } +
            listOf("Got the", "Right now", "Okay, what", "Oh no", "Oh, come", "Yes", "So the").associateWith { false }
        assertEquals(pieces, pieces.mapValues { (soFar, _) -> opener.mayBeAllOf(soFar) })
    }

    @Test
    fun aSentenceThatIsOnlyAnOpenerLeavesNothing() = after("Okay.", "Got it." to "", "Oh, okay." to "", "Yep." to "Yep.")
}
