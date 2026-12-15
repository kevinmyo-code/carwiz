package app.otto.voice

import app.otto.model.CarId
import kotlin.time.Instant

data class MemoryStore(val memories: List<Remembered>, val notes: List<CallNote>, val ledger: Map<Instant, DistillState>) {
    val pending: List<Instant> get() = ledger.filterValues { it is DistillState.Pending }.keys.sorted()

    fun knownFor(car: CarId?): List<Remembered> = memories.filter { it.car == null || it.car == car }

    fun tracked(call: PastCall): MemoryStore {
        if (call.started in ledger) return this
        val said = call.lines.count { it is PastLine.Said && it.who == TranscriptLine.Who.User }
        val state = when {
            call.garageCar == PastCallCar.Guest -> DistillState.Skipped(GUEST_CAR)
            call.garageCar == PastCallCar.Changed -> DistillState.Skipped(CAR_CHANGED)
            said < LEAST_USER_LINES -> DistillState.Skipped("fewer than $LEAST_USER_LINES lines from the user")
            else -> DistillState.Pending(attempts = 0)
        }
        return copy(ledger = ledger + (call.started to state))
    }

    fun skipped(call: Instant, reason: String): MemoryStore = copy(ledger = ledger + (call to DistillState.Skipped(reason)))

    fun skippedPending(reason: String): MemoryStore = copy(ledger = ledger.mapValues { (_, state) -> if (state is DistillState.Pending) DistillState.Skipped(reason) else state })

    fun skippedAll(reason: String): MemoryStore = copy(ledger = ledger.mapValues { DistillState.Skipped(reason) })

    fun forgotCall(call: Instant): MemoryStore = copy(
        memories = memories.mapNotNull { it.withoutSource(call) },
        notes = notes.filterNot { it.call == call },
        ledger = if (call in ledger) ledger + (call to DistillState.Skipped(CALL_DELETED)) else ledger,
    )

    fun forgotAllCalls(): MemoryStore = MemoryStore(emptyList(), emptyList(), ledger).skippedAll(CALL_DELETED)

    fun forgotCar(car: CarId): MemoryStore = copy(memories = memories.filterNot { it.car == car }, notes = notes.filterNot { it.car == car })

    fun forgot(item: MemoryItem): MemoryStore = when (item) {
        is MemoryItem.Learned -> copy(memories = memories.filterNot { it.id == item.id })
        is MemoryItem.Note -> copy(notes = notes.filterNot { it.call == item.call })
    }

    fun forgotEverything(): MemoryStore = MemoryStore(emptyList(), emptyList(), ledger.mapValues { (_, state) -> if (state.unread) DistillState.Skipped(FORGOTTEN) else state })

    fun failed(call: Instant, reason: String): MemoryStore {
        val pending = ledger[call] as? DistillState.Pending ?: return this
        val attempts = pending.attempts + 1
        val state = if (attempts >= MOST_ATTEMPTS) DistillState.GaveUp(reason) else DistillState.Pending(attempts)
        return copy(ledger = ledger + (call to state))
    }

    fun distilled(call: PastCall, gated: List<MemoryChange>, note: String?): MemoryStore {
        if (ledger[call.started] !is DistillState.Pending) return this
        val changed = gated.foldIndexed(memories) { index, kept, change -> kept.changedBy(change, index, call) }
        val noted = note?.let { text -> notes.filterNot { it.call == call.started } + CallNote(call.started, call.carId, text) } ?: notes
        return copy(memories = MemoryCaps.within(changed), notes = noted, ledger = ledger + (call.started to DistillState.Done))
    }

    private fun List<Remembered>.changedBy(change: MemoryChange, index: Int, call: PastCall): List<Remembered> {
        val at = call.started
        return when (change) {
            is MemoryChange.Learn -> this + learned(change, MemoryId("${at.toEpochMilliseconds()}-$index"), at, call.carId)
            is MemoryChange.Replace -> map { if (it.id == change.id) it.replaced(change.text, at) else it }
            is MemoryChange.Mentioned -> map { if (it.id == change.id) it.replaced(it.text, at) else it }
            is MemoryChange.Resolve -> map { if (it.id == change.id && it is Remembered.OpenIssue) it.copy(state = IssueState.Resolved(at), sources = it.sources + at) else it }
        }
    }

    private fun learned(change: MemoryChange.Learn, id: MemoryId, at: Instant, car: CarId?): Remembered = when (change.kind) {
        MemoryKind.AboutUser -> Remembered.AboutUser(id, change.text.trim(), at, setOf(at))
        MemoryKind.AboutCar -> Remembered.AboutCar(id, change.text.trim(), at, setOf(at), checkNotNull(car) { "the gate let a car memory through with no car" })
        MemoryKind.OpenIssue -> Remembered.OpenIssue(id, change.text.trim(), at, setOf(at), checkNotNull(car) { "the gate let an issue through with no car" }, IssueState.Open)
    }

    private fun Remembered.withoutSource(call: Instant): Remembered? {
        val left = sources - call
        if (left.isEmpty()) return null
        return when (this) {
            is Remembered.AboutUser -> copy(sources = left)
            is Remembered.AboutCar -> copy(sources = left)
            is Remembered.OpenIssue -> copy(sources = left)
        }
    }

    private fun Remembered.replaced(text: String, at: Instant): Remembered = when (this) {
        is Remembered.AboutUser -> copy(text = text.trim(), sources = sources + at)
        is Remembered.AboutCar -> copy(text = text.trim(), sources = sources + at)
        is Remembered.OpenIssue -> copy(text = text.trim(), sources = sources + at)
    }

    companion object {
        const val LEAST_USER_LINES = 2
        const val MOST_ATTEMPTS = 3
        const val GUEST_CAR = "the call was about a guest car"
        const val CAR_CHANGED = "the garage car changed during the call"
        const val CALL_DELETED = "the call was deleted"
        const val CAR_DELETED = "the car was deleted"
        const val SWITCHED_OFF = "remembering between calls was turned off"
        const val FORGOTTEN = "the user chose to forget everything"

        val Empty = MemoryStore(emptyList(), emptyList(), emptyMap())
    }
}
