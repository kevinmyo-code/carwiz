package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class MoreOfferedTest {
    private val offer = "It's the thermostat. Want me to walk you through it?"

    private fun lengthAfter(ottoLine: String, answer: String) =
        ReplyLength.of(listOf(ModelMessage.UserSaid("Why does it run cold?"), ModelMessage.OttoSaid(ottoLine), ModelMessage.UserSaid(answer)))

    private fun assertYesGets(length: ReplyLength, vararg ottoLines: String) = assertEquals(emptyList(), ottoLines.filter { lengthAfter(it, "Yeah.") != length })

    private fun assertAnswersGet(length: ReplyLength, vararg answers: String) = assertEquals(emptyList(), answers.filter { lengthAfter(offer, it) != length })

    @Test
    fun aYesToAnOfferToTellMoreGetsTheFullAnswer() {
        assertYesGets(
            ReplyLength.Full,
            offer,
            "Want me to explain what that means?",
            "Want the details?",
            "Want the short version or the details?",
            "Do you want the steps?",
            "Want me to give you the steps?",
            "Want me to list the steps?",
            "Want me to give you a few things to check?",
            "Want to hear the rest?",
            "Want me to tell you the rest?",
            "Want me to go over the rest?",
            "Should we go through the steps?",
            "Want to go over what I found?",
            "Do you want me to tell you how to check it?",
            "Want me to show you how?",
            "Want to know how to check it?",
            "Want to know why?",
            "Want me to tell you what to look for?",
            "Want to know more?",
            "Want me to tell you more?",
            "Want more detail?",
            "Want more on that?",
            "Want more?",
            "Want me to talk you through swapping it?",
            "Want me to, uh, walk you through it?",
            "Want me to break it down?",
            "Want me to go into more detail?",
            "Want me to go deeper on that?",
            "Want me to spell it out?",
            "Want me to keep going?",
            "Want the full story?",
            "Want a quick rundown?",
            "Want to hear your options?",
            "Should I go on?",
            "Shall I explain?",
            "Can I walk you through a quick check?",
            "Would you like to hear more?",
            "Would you like me to explain?",
            "Need me to walk you through it?",
            "There's more to it. Want to hear it?",
        )
    }

    @Test
    fun aBareQuestionOffersWhatOttoLastSaidHeCanDo() {
        assertYesGets(
            ReplyLength.Full,
            "It's the thermostat. I can walk you through it. Want me to?",
            "There's a few ways to check. I can explain them. Want me to?",
            "I could tell you how to test it. Should I?",
            "I'll go over the codes. Ready?",
            "Let me break it down. Sound good?",
            "I can walk you through checking it. It takes about five minutes. Want me to?",
            "I can give you the steps. Want them?",
        )
    }

    @Test
    fun everyPlainYesTakesTheOfferUp() {
        assertAnswersGet(
            ReplyLength.Full,
            "Yeah.",
            "Yes please.",
            "Sure, go ahead.",
            "Okay.",
            "Ok",
            "Yep!",
            "Sure.",
            "Please.",
            "Yeah, please.",
            "Yes, please do.",
            "Go for it.",
            "Sounds good.",
            "Absolutely.",
            "Uh, yeah.",
            "Yeah, let's hear it.",
            "That would be great.",
            "Yeah, tell me.",
            "How?",
        )
    }

    @Test
    fun anAnswerThatHoldsBackOrSaysSomethingElseStaysShort() {
        assertAnswersGet(ReplyLength.Short, "Yeah, but not now.", "Okay, later.", "Wait.", "No.", "No thanks.", "Not now.", "Yeah, it's a 2019.", "Okay, I just parked.", "I'm good.")
    }

    @Test
    fun aYesToAnyOtherOfferStaysShort() {
        assertYesGets(
            ReplyLength.Short,
            "Want me to pull your codes?",
            ClearWords.ask(listOf("P0420")),
            "Want me to check its recalls?",
            "Want me to save the details?",
            "Want me to check the rest of the codes?",
            "Want me to check a few things?",
            "Want me to send the details to the team?",
            "Want me to look into it?",
            "Want to keep going on that vacuum leak?",
            "Anything else you want me to keep track of?",
            OttoBrief.DEEPER_LOOK_OFFER,
            "That would explain the rough idle. I can clear the code. Want me to?",
        )
    }

    @Test
    fun aYesWhenOttosLastLineEndsWithNoOfferStaysShort() {
        assertYesGets(
            ReplyLength.Short,
            "I can walk you through it.",
            "I can walk you through it. What do you drive?",
            "Want me to walk you through it? Pull over first.",
            "Did the shop explain what they did?",
            "Did they go over the details with you?",
            "Do you have the rest of the codes?",
            "Do you know how many miles it has?",
            "Can I hear it?",
            "Is the noise more or less when it's warm?",
        )
        assertEquals(ReplyLength.Short, ReplyLength.of(listOf(ModelMessage.UserSaid("Yeah."))))
    }

    @Test
    fun onlyOttosLastLineMakesTheOffer() {
        val later = listOf(ModelMessage.OttoSaid(offer), ModelMessage.UserSaid("What's a thermostat?"), ModelMessage.OttoSaid("It's a valve for the coolant. Is it still running cold?"))
        assertEquals(ReplyLength.Short, ReplyLength.of(later + ModelMessage.UserSaid("Yeah.")))
    }
}
