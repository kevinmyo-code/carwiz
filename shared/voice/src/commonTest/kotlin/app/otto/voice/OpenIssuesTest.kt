package app.otto.voice

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class OpenIssuesTest {
    private val monday = Instant.parse("2026-12-14T09:00:00Z")
    private val gti = CarId("gti")
    private val civic = CarId("civic")

    private fun issue(id: String, text: String, car: CarId, mentioned: Instant, state: IssueState = IssueState.Open) =
        Remembered.OpenIssue(MemoryId(id), text, monday, setOf(mentioned), car, state)

    @Test
    fun eachCarGetsItsOpenIssuesNewestMentionFirst() {
        val memories = listOf(
            issue("1", "Shakes above 60 mph", gti, monday),
            issue("2", "Squeaks when cold", gti, monday + 2.days),
            issue("3", "Fixed the wipers", gti, monday + 3.days, IssueState.Resolved(monday + 3.days)),
            issue("4", "Pulls to the left", civic, monday + 1.days),
            Remembered.AboutCar(MemoryId("5"), "Lives in a garage", monday, setOf(monday), gti),
        )
        assertEquals(
            mapOf(gti to listOf("Squeaks when cold", "Shakes above 60 mph"), civic to listOf("Pulls to the left")),
            MemoryShelf.Kept(MemoryStore(memories, emptyList(), emptyMap())).openIssues(),
        )
    }

    @Test
    fun aShelfStillLoadingOrUnreadableHasNoOpenIssues() {
        assertEquals(emptyMap(), MemoryShelf.Loading.openIssues())
        assertEquals(emptyMap(), MemoryShelf.Unreadable.openIssues())
    }
}
