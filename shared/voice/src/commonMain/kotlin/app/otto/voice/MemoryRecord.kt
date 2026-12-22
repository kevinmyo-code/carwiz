package app.otto.voice

import app.otto.model.CarId
import app.otto.sync.SyncMarks
import kotlin.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

internal val memoryJson = Json { ignoreUnknownKeys = true }

@Serializable
internal data class MemoryRecord(
    val memories: List<RememberedRecord>,
    val notes: List<CallNoteRecord>,
    val ledger: List<LedgerRecord>,
    val profile: List<ProfileRecord> = emptyList(),
    val sync: JsonElement? = null,
    val forgotten: List<ForgottenRecord> = emptyList(),
    val emptiedMs: Long? = null,
    val brought: List<JoinRecord> = emptyList(),
) {
    fun store(): MemoryStore {
        val traits = profile.map(ProfileRecord::trait)
        require(traits.map { it.answer.slot }.distinct().size == traits.size) { "the profile has two values for one field" }
        return MemoryStore(
            memories.map(RememberedRecord::remembered),
            notes.map(CallNoteRecord::note),
            ledger.associate { it.callMs.instant() to it.state() },
            traits.associateBy { it.answer.slot },
            forgotten.associate { it.item() to it.atMs.instant() },
            emptiedMs?.instant(),
            brought.associate { it.joinedMs.instant() to it.brought.calls() },
        )
    }

    companion object {
        fun of(store: MemoryStore, marks: SyncMarks? = null) = MemoryRecord(
            store.memories.map(RememberedRecord::of),
            store.notes.map(CallNoteRecord::of),
            store.ledger.map { (call, state) -> LedgerRecord.of(call, state) },
            store.profile.values.sortedBy { it.answer.slot }.map(ProfileRecord::of),
            marks?.let { memoryJson.encodeToJsonElement(SyncMarks.serializer(), it) },
            store.forgotten.map { (item, at) -> ForgottenRecord(item.partKey.names, at.toEpochMilliseconds()) },
            store.emptiedAt?.toEpochMilliseconds(),
            store.brought.map { (joined, calls) -> JoinRecord(joined.toEpochMilliseconds(), BroughtRecord.of(calls)) },
        )
    }
}

@Serializable
internal data class ProfileRecord(
    val slot: String,
    val choice: String? = null,
    val learnedMs: Long,
    val amount: Int? = null,
    val name: String? = null,
    val place: String? = null,
) {
    fun trait(): ProfileTrait = ProfileTrait(answer(), learnedMs.instant())

    private fun answer(): ProfileAnswer = when (ProfileSlot.entries.firstOrNull { it.wire == slot } ?: throw IllegalArgumentException("the profile has an unknown field $slot")) {
        ProfileSlot.RepairBudget -> RepairBudget(requireNotNull(amount) { "the repair budget has no amount" })
        ProfileSlot.PreferredShop -> PreferredShop(requireNotNull(name) { "the preferred shop has no name" }, place)
        ProfileSlot.HandsOn, ProfileSlot.Tools, ProfileSlot.AnswerStyle, ProfileSlot.FixPreference ->
            choice?.let { ProfileChoice.of(slot, it) } ?: throw IllegalArgumentException("the profile has an unknown value $choice for $slot")
    }

    companion object {
        fun of(trait: ProfileTrait): ProfileRecord {
            val slot = trait.answer.slot.wire
            val learnedMs = trait.learned.toEpochMilliseconds()
            return when (val answer = trait.answer) {
                is ProfileChoice -> ProfileRecord(slot, choice = answer.wire, learnedMs = learnedMs)
                is RepairBudget -> ProfileRecord(slot, learnedMs = learnedMs, amount = answer.amount)
                is PreferredShop -> ProfileRecord(slot, learnedMs = learnedMs, name = answer.name, place = answer.place)
            }
        }
    }
}

@Serializable
internal data class RememberedRecord(
    val id: String,
    val kind: String,
    val text: String,
    val learnedMs: Long,
    val sourcesMs: List<Long>,
    val car: String? = null,
    val resolvedMs: Long? = null,
    val wordings: List<CallWordingRecord> = emptyList(),
    val nextCallAsk: NextCallAskRecord? = null,
) {
    fun remembered(): Remembered {
        val sources = sourcesMs.map { it.instant() }.toSet()
        require(sources.isNotEmpty()) { "memory $id has no source call" }
        val written = wordings.map(CallWordingRecord::wording)
        require(written.isEmpty() || written.map { it.call }.toSet() == sources) { "memory $id has wordings that do not match its source calls" }
        val known = MemoryKind.entries.firstOrNull { it.wire == kind } ?: throw IllegalArgumentException("memory $id has an unknown kind $kind")
        return when (known) {
            MemoryKind.AboutUser -> Remembered.AboutUser(MemoryId(id), text, learnedMs.instant(), sources, written)
            MemoryKind.AboutCar -> Remembered.AboutCar(MemoryId(id), text, learnedMs.instant(), sources, CarId(requireNotNull(car) { "car memory $id has no car" }), written)
            MemoryKind.OpenIssue -> Remembered.OpenIssue(
                MemoryId(id),
                text,
                learnedMs.instant(),
                sources,
                CarId(requireNotNull(car) { "issue $id has no car" }),
                resolvedMs?.let { IssueState.Resolved(it.instant()) } ?: IssueState.Open,
                written,
                nextCallAsk?.ask(),
            )
        }
    }

    companion object {
        fun of(memory: Remembered) = RememberedRecord(
            id = memory.id.value,
            kind = memory.kind.wire,
            text = memory.text,
            learnedMs = memory.learned.toEpochMilliseconds(),
            sourcesMs = memory.sources.map { it.toEpochMilliseconds() }.sorted(),
            car = memory.car?.value,
            resolvedMs = ((memory as? Remembered.OpenIssue)?.state as? IssueState.Resolved)?.at?.toEpochMilliseconds(),
            wordings = memory.wordings.map(CallWordingRecord::of),
            nextCallAsk = (memory as? Remembered.OpenIssue)?.nextCallAsk?.let(NextCallAskRecord::of),
        )
    }
}

@Serializable
internal data class NextCallAskRecord(val question: String, val callMs: Long) {
    fun ask() = NextCallAsk(question, callMs.instant())

    companion object {
        fun of(nextCallAsk: NextCallAsk) = NextCallAskRecord(nextCallAsk.question, nextCallAsk.call.toEpochMilliseconds())
    }
}

@Serializable
internal data class CallWordingRecord(val callMs: Long, val text: String, val resolvedMs: Long? = null, val wordsChanged: Boolean = true, val stateChanged: Boolean = true) {
    fun wording() = CallWording(callMs.instant(), text, resolvedMs?.instant(), wordsChanged, stateChanged)

    companion object {
        fun of(wording: CallWording) = CallWordingRecord(wording.call.toEpochMilliseconds(), wording.text, wording.resolved?.toEpochMilliseconds(), wording.wordsChanged, wording.stateChanged)
    }
}

@Serializable
internal data class CallNoteRecord(val callMs: Long, val car: String? = null, val text: String) {
    fun note() = CallNote(callMs.instant(), car?.let(::CarId), text)

    companion object {
        fun of(note: CallNote) = CallNoteRecord(note.call.toEpochMilliseconds(), note.car?.value, note.text)
    }
}

@Serializable
internal data class LedgerRecord(val callMs: Long, val state: String, val attempts: Int = 0, val reason: String? = null) {
    fun state(): DistillState = when (state) {
        PENDING -> DistillState.Pending(attempts)
        DONE -> DistillState.Done
        SKIPPED -> DistillState.Skipped(requireNotNull(reason) { "a skipped call has no reason" })
        GAVE_UP -> DistillState.GaveUp(requireNotNull(reason) { "a call given up on has no reason" })
        else -> throw IllegalArgumentException("unknown distil state $state")
    }

    companion object {
        private const val PENDING = "pending"
        private const val DONE = "done"
        private const val SKIPPED = "skipped"
        private const val GAVE_UP = "gave_up"

        fun of(call: Instant, state: DistillState): LedgerRecord {
            val ms = call.toEpochMilliseconds()
            return when (state) {
                is DistillState.Pending -> LedgerRecord(ms, PENDING, attempts = state.attempts)
                DistillState.Done -> LedgerRecord(ms, DONE)
                is DistillState.Skipped -> LedgerRecord(ms, SKIPPED, reason = state.reason)
                is DistillState.GaveUp -> LedgerRecord(ms, GAVE_UP, reason = state.reason)
            }
        }
    }
}

@Serializable
internal data class ForgottenRecord(val item: List<String>, val atMs: Long) {
    fun item(): MemoryItem = requireNotNull(memoryItem(item)) { "the memory forgot something unknown" }
}

@Serializable
internal data class JoinRecord(val joinedMs: Long, val brought: BroughtRecord)

private fun Long.instant() = Instant.fromEpochMilliseconds(this)
