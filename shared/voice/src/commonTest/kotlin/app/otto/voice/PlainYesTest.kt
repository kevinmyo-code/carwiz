package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class PlainYesTest {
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
    fun onlyAWholeAnswerFromTheYesSetClears() {
        assertEquals(clearAnswers, clearAnswers.map { (said, _) -> said to PlainYes.ClearCodes.heard(said) })
    }
}
