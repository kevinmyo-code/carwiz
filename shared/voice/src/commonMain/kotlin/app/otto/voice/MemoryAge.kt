package app.otto.voice

import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

object MemoryAge {
    val KEPT_FOR = TRANSCRIPT_KEPT_FOR
    val ISSUE_CLOSES_AFTER = 90.days
    val CLOSED_SHOWN_FOR = 30.days

    fun aged(store: MemoryStore, now: Instant): MemoryStore {
        val oldest = now - KEPT_FOR
        val memories = store.memories.filter { it.lastMentioned > oldest }.map { closed(MemoryHistory.pruned(it, oldest), now) }.filterNot { gone(it, now) }
        return store.copy(
            memories = memories,
            notes = store.notes.filter { it.call > oldest },
            ledger = store.ledger.filterKeys { it > oldest },
            profile = store.profile.filterValues { it.learned > oldest },
            forgotten = store.forgotten.filterValues { it > oldest },
            emptiedAt = store.emptiedAt?.takeIf { it > oldest },
            brought = store.brought.filterKeys { it > oldest },
        )
    }

    private fun closed(memory: Remembered, now: Instant): Remembered {
        if (memory !is Remembered.OpenIssue || memory.state != IssueState.Open) return memory
        val closesAt = memory.lastMentioned + ISSUE_CLOSES_AFTER
        return if (closesAt <= now) memory.copy(state = IssueState.Resolved(closesAt)) else memory
    }

    private fun gone(memory: Remembered, now: Instant): Boolean {
        val state = (memory as? Remembered.OpenIssue)?.state as? IssueState.Resolved ?: return false
        return state.at + CLOSED_SHOWN_FOR <= now
    }
}
