package app.otto.voice

import kotlin.time.Instant

internal object MemoryHistory {
    fun learned(text: String, at: Instant): List<CallWording> = listOf(CallWording(at, text, null, wordsChanged = true, stateChanged = true))

    fun mentioned(memory: Remembered, at: Instant): Remembered = kept(memory, CallWording(at, memory.text, resolvedAt(memory), wordsChanged = false, stateChanged = false))

    fun reworded(memory: Remembered, text: String, at: Instant): Remembered = shown(memory, CallWording(at, text.trim(), resolvedAt(memory), wordsChanged = true, stateChanged = false))

    fun asking(memory: Remembered, question: String?, at: Instant): Remembered =
        if (memory is Remembered.OpenIssue) memory.copy(nextCallAsk = question?.let { NextCallAsk(it.trim(), at) }) else memory

    fun resolved(issue: Remembered.OpenIssue, at: Instant): Remembered = shown(issue, CallWording(at, issue.text, at, wordsChanged = false, stateChanged = true))

    fun withoutCalls(memory: Remembered, gone: (Instant) -> Boolean): Remembered? {
        if (memory.sources.none(gone)) return memory
        val left = wordings(memory).filterNot { gone(it.call) }
        if (left.isEmpty()) return null
        return memory.showing(left).withoutFollowUpFrom(gone)
    }

    private fun Remembered.withoutFollowUpFrom(gone: (Instant) -> Boolean): Remembered =
        if (this is Remembered.OpenIssue && nextCallAsk?.call?.let(gone) == true) copy(nextCallAsk = null) else this

    fun joined(older: Remembered, newer: Remembered): Remembered {
        if (older == newer) return newer
        val recordedLast = listOf(older, newer).sortedBy { it.wordings.isNotEmpty() }
        val byCall = recordedLast.flatMap(::wordings).associateBy { it.call }
        return newer.showing(byCall.values.sortedBy { it.call }).askingWhatItsLastWordsLeft(listOf(newer, older))
    }

    fun asOne(sameFacts: List<Remembered>): Remembered {
        val byId = sameFacts.sortedBy { it.id.value }
        val byCall = byId.flatMap(::wordings).groupBy { it.call }.values.map { it.reduce(::whatOneCallSaid) }
        return byId.first().showing(byCall.sortedBy { it.call }).askingWhatItsLastWordsLeft(byId)
    }

    private fun whatOneCallSaid(one: CallWording, other: CallWording) = CallWording(
        one.call,
        if (other.wordsChanged && !one.wordsChanged) other.text else one.text,
        if (other.stateChanged && !one.stateChanged) other.resolved else one.resolved,
        one.wordsChanged || other.wordsChanged,
        one.stateChanged || other.stateChanged,
    )

    private fun Remembered.askingWhatItsLastWordsLeft(versions: List<Remembered>): Remembered {
        if (this !is Remembered.OpenIssue) return this
        val lastWords = wordings.latest { it.wordsChanged }.call
        return copy(nextCallAsk = versions.mapNotNull { (it as? Remembered.OpenIssue)?.nextCallAsk }.firstOrNull { it.call == lastWords })
    }

    fun pruned(memory: Remembered, oldest: Instant): Remembered {
        val wordings = memory.wordings
        if (wordings.isEmpty()) return memory
        val shown = setOfNotNull(wordings.latest { it.wordsChanged }, wordings.takeIf { memory is Remembered.OpenIssue }?.latest { it.stateChanged })
        val kept = wordings.filter { it.call > oldest || it in shown }
        return if (kept.size == wordings.size) memory else memory.holding(kept)
    }

    private fun wordings(memory: Remembered): List<CallWording> =
        memory.wordings.ifEmpty { memory.sources.sorted().map { CallWording(it, memory.text, resolvedAt(memory), wordsChanged = true, stateChanged = true) } }

    private fun kept(memory: Remembered, wording: CallWording): Remembered = memory.holding(wordings(memory).filterNot { it.call == wording.call } + wording)

    private fun Remembered.holding(wordings: List<CallWording>): Remembered {
        val sources = wordings.map { it.call }.toSet()
        return when (this) {
            is Remembered.AboutUser -> copy(sources = sources, wordings = wordings)
            is Remembered.AboutCar -> copy(sources = sources, wordings = wordings)
            is Remembered.OpenIssue -> copy(sources = sources, wordings = wordings)
        }
    }

    private fun shown(memory: Remembered, wording: CallWording): Remembered = kept(memory, wording).let { it.showing(it.wordings) }

    private fun List<CallWording>.latest(changed: (CallWording) -> Boolean): CallWording = filter(changed).maxByOrNull { it.call } ?: maxBy { it.call }

    private fun resolvedAt(memory: Remembered): Instant? = ((memory as? Remembered.OpenIssue)?.state as? IssueState.Resolved)?.at

    private fun Remembered.showing(wordings: List<CallWording>): Remembered {
        val words = wordings.latest { it.wordsChanged }
        val state = wordings.latest { it.stateChanged }
        val sources = wordings.map { it.call }.toSet()
        return when (this) {
            is Remembered.AboutUser -> copy(text = words.text, sources = sources, wordings = wordings)
            is Remembered.AboutCar -> copy(text = words.text, sources = sources, wordings = wordings)
            is Remembered.OpenIssue -> copy(
                text = words.text,
                sources = sources,
                wordings = wordings,
                state = state.resolved?.let(IssueState::Resolved) ?: IssueState.Open,
            )
        }
    }
}
