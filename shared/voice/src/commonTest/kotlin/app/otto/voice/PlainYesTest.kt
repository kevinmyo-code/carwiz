package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class PlainYesTest {
    private val feedbackAnswers = listOf(
        "Yes." to true,
        "Yes, send it." to true,
        "Go ahead." to true,
        "Okay." to true,
        "OK" to true,
        "Yup!" to true,
        "Send that." to true,
        "Yes, send that." to true,
        "Yeah, go ahead." to true,
        "Sounds good." to true,
        "yes, but don't send it" to false,
        "send it later" to false,
        "okay but not now" to false,
        "go ahead later" to false,
        "don't send that" to false,
        "sounds good but wait" to false,
        "Alright, do it." to false,
        "No, never mind." to false,
        null to false,
    )

    private val clearAnswers = listOf(
        "Yes." to true,
        "Yeah, clear them." to true,
        "Clear it." to true,
        "Do it." to true,
        "Go ahead." to true,
        "Okay." to true,
        "Yes, but not yet" to false,
        "clear them later" to false,
        "don't clear it" to false,
        "wait, what will that do?" to false,
        "No." to false,
        "What codes do I have?" to false,
        null to false,
    )

    @Test
    fun onlyAWholeAnswerFromTheYesSetSends() {
        assertEquals(feedbackAnswers, feedbackAnswers.map { (said, _) -> said to PlainYes.SendFeedback.heard(said) })
    }

    @Test
    fun onlyAWholeAnswerFromTheYesSetClears() {
        assertEquals(clearAnswers, clearAnswers.map { (said, _) -> said to PlainYes.ClearCodes.heard(said) })
    }
}
