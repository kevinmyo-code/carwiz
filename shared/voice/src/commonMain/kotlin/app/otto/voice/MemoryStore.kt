package app.otto.voice

import app.otto.model.CarId
import kotlin.time.Instant

data class MemoryStore(
    val memories: List<Remembered>,
    val notes: List<CallNote>,
    val ledger: Map<Instant, DistillState>,
    val profile: Map<ProfileSlot, ProfileTrait> = emptyMap(),
    val forgotten: Map<MemoryItem, Instant> = emptyMap(),
    val emptiedAt: Instant? = null,
    val brought: Map<Instant, Set<Instant>> = emptyMap(),
) {
    val pending: List<Instant> get() = ledger.filterValues { it is DistillState.Pending }.keys.sorted()

    val deletedCalls: Set<Instant> get() = ledger.filterValues { it == DistillState.Skipped(CALL_DELETED) }.keys

    fun knownFor(car: CarId?): List<Remembered> = memories.filter { it.car == null || it.car == car }

    fun tracked(call: PastCall): MemoryStore {
        if (call.started in ledger) return this
        val state = when {
            call.garageCar == PastCallCar.Guest -> DistillState.Skipped(GUEST_CAR)
            call.garageCar == PastCallCar.Changed -> DistillState.Skipped(CAR_CHANGED)
            OttoTool.Forget.toolName in call.tools -> DistillState.Skipped(FORGOT_IN_CALL)
            !saidASentence(call) -> DistillState.Skipped(NO_SENTENCE)
            else -> DistillState.Pending(attempts = 0)
        }
        return copy(ledger = ledger + (call.started to state))
    }

    fun skipped(call: Instant, reason: String): MemoryStore = copy(ledger = ledger + (call to DistillState.Skipped(reason)))

    fun skippedPending(reason: String): MemoryStore = copy(ledger = ledger.mapValues { (_, state) -> if (state is DistillState.Pending) DistillState.Skipped(reason) else state })

    fun skippedAll(reason: String): MemoryStore = copy(ledger = ledger.mapValues { DistillState.Skipped(reason) })

    fun forgotCall(call: Instant): MemoryStore = copy(
        memories = memories.mapNotNull { memory -> MemoryHistory.withoutCalls(memory) { it == call } },
        notes = notes.filterNot { it.call == call },
        profile = profile.filterValues { it.learned != call },
        ledger = ledger + (call to DistillState.Skipped(CALL_DELETED)),
    )

    fun forgotAllCalls(): MemoryStore = emptied().skippedAll(CALL_DELETED)

    fun forgotCar(car: CarId): MemoryStore = copy(memories = memories.filterNot { it.car == car }, notes = notes.filterNot { it.car == car })

    fun forgot(item: MemoryItem, at: Instant): MemoryStore = without(item).copy(forgotten = forgotten + (item to at))

    fun without(item: MemoryItem): MemoryStore = when (item) {
        is MemoryItem.Learned -> copy(memories = memories.filterNot { it.id == item.id })
        is MemoryItem.Note -> copy(notes = notes.filterNot { it.call == item.call })
        is MemoryItem.Profile -> copy(profile = profile - item.slot)
    }

    fun taken(item: MemoryItem): Forgotten? = when (item) {
        is MemoryItem.Learned -> memories.indexOfFirst { it.id == item.id }.takeIf { it >= 0 }?.let { Forgotten.Learned(memories[it], it) }
        is MemoryItem.Note -> notes.indexOfFirst { it.call == item.call }.takeIf { it >= 0 }?.let { Forgotten.Note(notes[it], it) }
        is MemoryItem.Profile -> profile[item.slot]?.let(Forgotten::Profile)
    }

    fun restored(item: Forgotten): MemoryStore = putBack(item).copy(forgotten = forgotten - item.item)

    private fun putBack(item: Forgotten): MemoryStore = when (item) {
        is Forgotten.Learned -> {
            val kept = MemoryHistory.withoutCalls(item.memory, ::gone)
            if (kept == null || memories.any { it.id == kept.id }) this else copy(memories = memories.inserted(item.at, kept))
        }
        is Forgotten.Note -> if (gone(item.note.call) || notes.any { it.call == item.note.call }) this else copy(notes = notes.inserted(item.at, item.note))
        is Forgotten.Profile -> {
            val slot = item.trait.answer.slot
            if (gone(item.trait.learned) || slot in profile) this else copy(profile = profile + (slot to item.trait))
        }
    }

    private fun gone(call: Instant): Boolean = ledger[call] == DistillState.Skipped(CALL_DELETED)

    private fun <T> List<T>.inserted(at: Int, item: T): List<T> = toMutableList().apply { add(at.coerceIn(0, size), item) }

    fun forgotEverything(): MemoryStore = emptied().copy(ledger = ledger.mapValues { (_, state) -> if (state.unread) DistillState.Skipped(FORGOTTEN) else state })

    private fun emptied(): MemoryStore = copy(memories = emptyList(), notes = emptyList(), profile = emptyMap())

    fun failed(call: Instant, reason: String): MemoryStore {
        val pending = ledger[call] as? DistillState.Pending ?: return this
        val attempts = pending.attempts + 1
        val state = if (attempts >= MOST_ATTEMPTS) DistillState.GaveUp(reason) else DistillState.Pending(attempts)
        return copy(ledger = ledger + (call to state))
    }

    fun distilled(call: PastCall, gated: List<MemoryChange>, note: String?, answers: List<ProfileAnswer> = emptyList()): MemoryStore {
        if (ledger[call.started] !is DistillState.Pending) return this
        val changed = gated.foldIndexed(memories) { index, kept, change -> kept.changedBy(change, index, call) }
        val noted = note?.let { text -> notes.filterNot { it.call == call.started } + CallNote(call.started, call.carId, text) } ?: notes
        return copy(memories = changed, notes = noted, profile = profile.learned(answers, call.started), ledger = ledger + (call.started to DistillState.Done))
    }

    private fun Map<ProfileSlot, ProfileTrait>.learned(answers: List<ProfileAnswer>, at: Instant): Map<ProfileSlot, ProfileTrait> =
        this + answers.filter { answer -> this[answer.slot].let { it == null || it.learned <= at } }.associate { it.slot to ProfileTrait(it, at) }

    private fun List<Remembered>.changedBy(change: MemoryChange, index: Int, call: PastCall): List<Remembered> {
        val at = call.started
        return when (change) {
            is MemoryChange.Learn -> this + MemoryHistory.asking(learned(change, MemoryId("${at.toEpochMilliseconds()}-$index"), at, call.carId), change.ask, at)
            is MemoryChange.Replace -> map { if (it.id == change.id) MemoryHistory.asking(MemoryHistory.reworded(it, change.text, at), change.ask, at) else it }
            is MemoryChange.Mentioned -> map { if (it.id == change.id) MemoryHistory.mentioned(it, at) else it }
            is MemoryChange.Resolve -> map { if (it.id == change.id && it is Remembered.OpenIssue) MemoryHistory.resolved(it, at) else it }
        }
    }

    private fun learned(change: MemoryChange.Learn, id: MemoryId, at: Instant, car: CarId?): Remembered {
        val text = change.text.trim()
        val first = MemoryHistory.learned(text, at)
        return when (change.kind) {
            MemoryKind.AboutUser -> Remembered.AboutUser(id, text, at, setOf(at), first)
            MemoryKind.AboutCar -> Remembered.AboutCar(id, text, at, setOf(at), checkNotNull(car) { "the gate let a car memory through with no car" }, first)
            MemoryKind.OpenIssue -> Remembered.OpenIssue(id, text, at, setOf(at), checkNotNull(car) { "the gate let an issue through with no car" }, IssueState.Open, first)
        }
    }

    companion object {
        const val LEAST_WORDS = 4
        const val MOST_ATTEMPTS = 3
        const val NO_SENTENCE = "the user said no line of $LEAST_WORDS or more words"
        const val GUEST_CAR = "the call was about a guest car"
        const val CAR_CHANGED = "the garage car changed during the call"
        const val CALL_DELETED = "the call was deleted"
        const val CAR_DELETED = "the car was deleted"
        const val SWITCHED_OFF = "remembering between calls was turned off"
        const val FORGOT_IN_CALL = "the user asked to forget something in the call"
        const val FORGOTTEN = "the user chose to forget everything"

        val Empty = MemoryStore(emptyList(), emptyList(), emptyMap())

        private val spaces = Regex("\\s+")

        private fun saidASentence(call: PastCall): Boolean = call.lines.any { line ->
            line is PastLine.Said && line.who == TranscriptLine.Who.User && line.text.split(spaces).count { word -> word.any(Char::isLetterOrDigit) } >= LEAST_WORDS
        }
    }
}
