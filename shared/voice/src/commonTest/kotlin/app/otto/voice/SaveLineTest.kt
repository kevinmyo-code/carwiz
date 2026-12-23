package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class SaveLineTest {
    private val saysItWasSaved = Regex("\\b(got it|got (that|your .+) down|saved|logged|in the (garage|log))\\b", RegexOption.IGNORE_CASE)

    private fun SaveLine.said(fill: String) = wordings.map { it.said(fill, opened = true) to it.said(fill, opened = false) }

    @Test
    fun everyLineThatConfirmsASaveSaysItWasSavedAlsoWithoutItsOpener() {
        val lines = listOf(SaveLine.FirstCar, SaveLine.Details, SaveLine.ServiceLogged).flatMap { it.said("2019 Honda Civic") }.flatMap { it.toList() }
        assertEquals(emptyList(), lines.filterNot(saysItWasSaved::containsMatchIn))
    }

    @Test
    fun aSavedDetailIsReadBackAndThenSaidToBeSaved() {
        assertEquals(
            listOf(
                "Got it, gasoline." to "Gasoline, all saved.",
                "Okay, gasoline. That's saved." to "Gasoline. That's saved.",
                "Right, gasoline. I've got that down." to "Gasoline. I've got that down.",
            ),
            SaveLine.Details.said("gasoline"),
        )
    }

    @Test
    fun aLoggedServiceIsReadBackAndThenSaidToBeLogged() {
        assertEquals(
            listOf(
                "Got it, oil change about 3 months ago." to "Oil change about 3 months ago, all logged.",
                "Okay, oil change about 3 months ago. It's in the log." to "Oil change about 3 months ago. It's in the log.",
                "Nice, oil change about 3 months ago. That's in the log." to "Oil change about 3 months ago. That's in the log.",
            ),
            SaveLine.ServiceLogged.said("oil change about 3 months ago"),
        )
    }
}
