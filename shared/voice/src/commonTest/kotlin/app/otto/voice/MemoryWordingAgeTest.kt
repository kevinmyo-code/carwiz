package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days

class MemoryWordingAgeTest {
    private val start = lastWeek
    private val learned = CallWording(start, "Shakes above 60 mph", null, wordsChanged = true, stateChanged = true)
    private val reworded = CallWording(start + 5.days, "Shakes above 70 mph", null, wordsChanged = true, stateChanged = false)
    private val mentioned = CallWording(start + 300.days, "Shakes above 70 mph", null, wordsChanged = false, stateChanged = false)
    private val now = start + MemoryAge.KEPT_FOR + 30.days

    private fun aged(memory: Remembered) = MemoryAge.aged(MemoryStore(listOf(memory), emptyList(), emptyMap()), now).memories.single()

    @Test
    fun wordsOlderThanAYearGoExceptTheWordsShown() {
        val fact = Remembered.AboutUser(MemoryId("shake"), reworded.text, start, setOf(learned.call, reworded.call, mentioned.call), listOf(learned, reworded, mentioned))
        val kept = aged(fact)
        assertEquals(listOf(reworded, mentioned), kept.wordings)
        assertEquals(setOf(reworded.call, mentioned.call), kept.sources)
        assertEquals("Shakes above 70 mph", kept.text)
    }

    @Test
    fun anIssueAlsoKeepsTheWordingItsStateComesFrom() {
        val issue = Remembered.OpenIssue(
            MemoryId("shake"), reworded.text, start, setOf(learned.call, reworded.call, mentioned.call), gtiId, IssueState.Open, listOf(learned, reworded, mentioned),
        )
        assertEquals(listOf(learned, reworded, mentioned), aged(issue).wordings)
    }

    @Test
    fun aMemoryMentionedOnEveryCallKeepsOnlyAYearOfWordings() {
        val daily = (1..400).map { CallWording(start + it.days, "Does their own oil changes", null, wordsChanged = false, stateChanged = false) }
        val fact = Remembered.AboutUser(MemoryId("oil"), "Does their own oil changes", start, (listOf(learned.copy(text = "Does their own oil changes")) + daily).map { it.call }.toSet(), listOf(learned.copy(text = "Does their own oil changes")) + daily)
        val kept = aged(fact).wordings
        assertEquals(start, kept.first().call)
        assertEquals(true, kept.drop(1).all { it.call > now - MemoryAge.KEPT_FOR })
    }
}
