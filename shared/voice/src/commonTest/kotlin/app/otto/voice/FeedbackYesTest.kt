package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class FeedbackYesTest {
    private val answers = listOf(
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

    @Test
    fun onlyAWholeAnswerFromTheYesSetSends() {
        assertEquals(answers, answers.map { (said, _) -> said to FeedbackYes.sendsIt(said) })
    }
}
