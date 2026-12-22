package app.otto.model

data class EntryDetails(val cost: Money? = null, val doneBy: DoneBy? = null, val note: EntryNote? = null) {
    fun orElse(other: EntryDetails) = EntryDetails(cost ?: other.cost, doneBy ?: other.doneBy, note ?: other.note)
}

@ConsistentCopyVisibility
data class DoneBy private constructor(val text: String) {
    companion object {
        const val MOST_CHARS = 60

        fun of(words: String): DoneBy? = words.trim().takeIf { it.isNotEmpty() && it.length <= MOST_CHARS }?.let(::DoneBy)
    }
}

@ConsistentCopyVisibility
data class EntryNote private constructor(val text: String) {
    companion object {
        const val MOST_CHARS = 500

        fun of(words: String): EntryNote? = words.trim().takeIf { it.isNotEmpty() && it.length <= MOST_CHARS }?.let(::EntryNote)
    }
}
