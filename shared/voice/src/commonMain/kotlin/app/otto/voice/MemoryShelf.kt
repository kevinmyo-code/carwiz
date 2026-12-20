package app.otto.voice

import app.otto.model.CarId

sealed interface MemoryShelf {
    data object Loading : MemoryShelf

    data object Unreadable : MemoryShelf

    data class Kept(val store: MemoryStore) : MemoryShelf
}

fun MemoryShelf.openIssues(): Map<CarId, List<String>> = (this as? MemoryShelf.Kept)?.store?.memories.orEmpty()
    .filterIsInstance<Remembered.OpenIssue>()
    .filter { it.state == IssueState.Open }
    .sortedByDescending { it.lastMentioned }
    .groupBy({ it.car }, { it.text })
