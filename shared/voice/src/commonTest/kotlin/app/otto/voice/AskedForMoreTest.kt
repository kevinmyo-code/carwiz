package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class AskedForMoreTest {
    private fun lengthAfter(words: String) = ReplyLength.of(listOf(ModelMessage.UserSaid(words)))

    @Test
    fun goOnAndKeepGoingOnTheirOwnAskForMore() {
        listOf(
            "Go on.",
            "Keep going!",
            "Yeah, go on.",
            "Okay keep going please",
            "Uh, yes, so go on then, Otto.",
            "Um, ok, well, sure, keep going.",
            "And then? Go on.",
        ).forEach { assertEquals(ReplyLength.Full, lengthAfter(it), it) }
    }

    @Test
    fun goOnAndKeepGoingInsideAQuestionOrAPlanDoNotAskForMore() {
        listOf(
            "Can I keep going?",
            "Can I go on the highway?",
            "Should I keep going or stop?",
            "I'll keep going then.",
            "Yeah, please go on the highway, then.",
            "Okay, sure.",
        ).forEach { assertEquals(ReplyLength.Short, lengthAfter(it), it) }
    }

    @Test
    fun everyOtherPhraseStillAsksForMoreAnywhereInTheWords() {
        listOf("Can I keep going, and can you explain why?", "Okay, go on and tell me more about it.").forEach { assertEquals(ReplyLength.Full, lengthAfter(it), it) }
    }
}
