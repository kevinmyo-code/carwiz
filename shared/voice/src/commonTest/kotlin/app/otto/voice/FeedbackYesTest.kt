package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class FeedbackYesTest {
    private val answers = listOf(
        "Yes." to true,
        "Yes, send it." to true,
        "Go ahead." to true,
        "yes, but don't send it" to false,
        "send it later" to false,
        "No, never mind." to false,
        "Okay." to false,
        "Yes, send that." to false,
        null to false,
    )

    @Test
    fun onlyAPlainYesOrYesSendItSends() {
        assertEquals(answers, answers.map { (said, _) -> said to FeedbackYes.sendsIt(said) })
    }
}
