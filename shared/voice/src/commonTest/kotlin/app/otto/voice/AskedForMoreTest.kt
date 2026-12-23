package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class AskedForMoreTest {
    private fun lengthAfter(words: String) = ReplyLength.of(listOf(ModelMessage.UserSaid(words)))

    private fun String.asAGuessHearsIt() = lowercase().filter { it.isLetterOrDigit() || it in " '" }

    private fun assertAsksForMore(vararg said: String) =
        assertEquals(emptyList(), said.flatMap { listOf(it, it.asAGuessHearsIt()) }.filter { lengthAfter(it) != ReplyLength.Full })

    private fun assertStaysShort(vararg said: String) = assertEquals(emptyList(), said.filter { lengthAfter(it) != ReplyLength.Short })

    @Test
    fun wordsThatMeanMoreOnlyOnTheirOwnAskForMoreThere() {
        assertAsksForMore(
            "Go on.",
            "Keep going!",
            "Keep talking.",
            "Continue.",
            "Carry on.",
            "Elaborate.",
            "Say more.",
            "More.",
            "A little more.",
            "Give me more.",
            "I'd like more.",
            "Is there more?",
            "Is there more to it?",
            "What else?",
            "What else is there?",
            "What else can you tell me?",
            "Anything else?",
            "Is there anything else I should know?",
            "The rest.",
        )
    }

    @Test
    fun smallWordsAroundThemChangeNothing() {
        assertAsksForMore(
            "Yeah, go on.",
            "Okay keep going please",
            "Uh, yes, so go on then, Otto.",
            "Um, ok, well, sure, keep going.",
            "And then? Go on.",
            "Go ahead, keep going.",
            "More please.",
            "Yeah, more.",
            "Can you continue?",
            "Carry on then.",
            "Got it. What else?",
            "Right, go on.",
            "Yep, go on.",
            "Hmm. What else you got?",
            "All right, keep going.",
            "That makes sense. Go on.",
            "Thanks, what else?",
        )
    }

    @Test
    fun theSameWordsInsideAQuestionOrAPlanDoNotAskForMore() {
        assertStaysShort(
            "Can I keep going?",
            "Can I go on the highway?",
            "Should I keep going or stop?",
            "Would you keep going?",
            "Keep going, right?",
            "I'll keep going then.",
            "Yeah, please go on the highway, then.",
            "Okay, sure.",
            "Can I continue?",
            "Can I continue driving?",
            "Is it safe to continue?",
            "Should I carry on?",
            "I carry on my roof.",
            "Is there more oil in it?",
            "Do I need more oil?",
            "Is it more expensive?",
            "More or less.",
            "No more, please.",
            "I don't want more.",
            "What else could it be?",
            "Does it need anything else?",
            "Is there anything else wrong with it?",
            "The rest is fine.",
            "The rest of the car is fine.",
            "It had an elaborate sound system.",
        )
    }

    @Test
    fun everyOtherPhraseAsksForMoreAnywhereInTheWords() {
        assertAsksForMore(
            "Can I keep going, and can you explain why?",
            "Okay, go on and tell me more about it.",
            "Can you elaborate?",
            "Could you elaborate on that?",
            "Can you expand on that a bit?",
            "Tell me the rest.",
            "I want to hear the rest.",
            "Give me the long version.",
            "Give me the full rundown.",
            "What's the whole story?",
            "Walk me thru it.",
            "Talk me through it.",
            "What are my options?",
            "What options do I have?",
            "Tell me a little more.",
            "I want to know more.",
            "Could you say a bit more?",
            "I need more info.",
            "Can you be more specific?",
            "Can you break that down?",
            "Can you go over it with me?",
            "Can you go over the codes again?",
            "Spell it out for me.",
            "Tell me all about it.",
            "Show me how to check it.",
            "Fill me in.",
        )
    }

    @Test
    fun wordsThatOnlySoundLikeThosePhrasesStayShort() {
        assertStaysShort(
            "Can you go through a car wash with it in?",
            "Will these tires take me through the winter?",
            "It clunks when I go over a bump.",
            "Can you go over 5,000 miles on an oil change?",
            "Long story short, it died.",
            "What options does the GTI have?",
            "Tell me one more time.",
            "Tell me if I need more oil.",
            "It's more of a rattle.",
            "Did it break down?",
        )
    }
}
