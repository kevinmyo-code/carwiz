package app.otto.voice

import app.otto.model.CarId
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

object RecallSlice {
    const val USER_FACTS = 8
    const val CAR_FACTS = 5
    const val OPEN_ISSUES = 3
    const val CALL_NOTES = 2
    val NOTES_WITHIN = 14.days

    fun of(store: MemoryStore, now: Instant): Recall.Known {
        val user = store.memories.filterIsInstance<Remembered.AboutUser>().newest(USER_FACTS)
        val facts = store.memories.filterIsInstance<Remembered.AboutCar>().groupBy { it.car }
        val issues = store.memories.filterIsInstance<Remembered.OpenIssue>().filter { it.state == IssueState.Open }.groupBy { it.car }
        val notes = store.notes.filter { it.call > now - NOTES_WITHIN }.mapNotNull { note -> note.car?.let { it to note } }.groupBy({ it.first }, { it.second })
        val cars = (facts.keys + issues.keys + notes.keys).associateWith { car -> carRecall(car, facts, issues, notes) }
        val unread = store.ledger.filterValues { it.unread }.keys.sortedDescending()
        return Recall.Known(user, cars, unread, store.profile.values.map { it.answer }.sortedBy { it.slot })
    }

    private fun carRecall(
        car: CarId,
        facts: Map<CarId, List<Remembered.AboutCar>>,
        issues: Map<CarId, List<Remembered.OpenIssue>>,
        notes: Map<CarId, List<CallNote>>,
    ) = CarRecall(
        facts[car].orEmpty().newest(CAR_FACTS),
        issues[car].orEmpty().newest(OPEN_ISSUES),
        notes[car].orEmpty().sortedByDescending { it.call }.take(CALL_NOTES),
    )
}
