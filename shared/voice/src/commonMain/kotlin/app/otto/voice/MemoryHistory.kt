package app.otto.voice

import kotlin.time.Instant

internal object MemoryHistory {
    fun learned(text: String, at: Instant): List<CallWording> = listOf(CallWording(at, text, null, changed = true))

    fun mentioned(memory: Remembered, at: Instant): Remembered = kept(memory, CallWording(at, memory.text, resolvedAt(memory), changed = false))

    fun reworded(memory: Remembered, text: String, at: Instant): Remembered = shown(memory, CallWording(at, text.trim(), resolvedAt(memory), changed = true))

    fun resolved(issue: Remembered.OpenIssue, at: Instant): Remembered = shown(issue, CallWording(at, issue.text, at, changed = true))

    fun withoutCall(memory: Remembered, call: Instant): Remembered? {
        val left = wordings(memory).filterNot { it.call == call }
        if (left.isEmpty()) return null
        return memory.showing(left)
    }

    private fun wordings(memory: Remembered): List<CallWording> =
        memory.wordings.ifEmpty { memory.sources.sorted().map { CallWording(it, memory.text, resolvedAt(memory), changed = true) } }

    private fun kept(memory: Remembered, wording: CallWording): Remembered {
        val wordings = wordings(memory).filterNot { it.call == wording.call } + wording
        val sources = wordings.map { it.call }.toSet()
        return when (memory) {
            is Remembered.AboutUser -> memory.copy(sources = sources, wordings = wordings)
            is Remembered.AboutCar -> memory.copy(sources = sources, wordings = wordings)
            is Remembered.OpenIssue -> memory.copy(sources = sources, wordings = wordings)
        }
    }

    private fun shown(memory: Remembered, wording: CallWording): Remembered = kept(memory, wording).let { it.showing(it.wordings) }

    private fun resolvedAt(memory: Remembered): Instant? = ((memory as? Remembered.OpenIssue)?.state as? IssueState.Resolved)?.at

    private fun Remembered.showing(wordings: List<CallWording>): Remembered {
        val shown = wordings.filter { it.changed }.maxByOrNull { it.call } ?: wordings.maxBy { it.call }
        val sources = wordings.map { it.call }.toSet()
        return when (this) {
            is Remembered.AboutUser -> copy(text = shown.text, sources = sources, wordings = wordings)
            is Remembered.AboutCar -> copy(text = shown.text, sources = sources, wordings = wordings)
            is Remembered.OpenIssue -> copy(
                text = shown.text,
                sources = sources,
                wordings = wordings,
                state = shown.resolved?.let(IssueState::Resolved) ?: IssueState.Open,
            )
        }
    }
}
