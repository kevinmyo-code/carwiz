package app.otto.voice

import app.otto.model.ServiceEntry

data class NumberedEntry(val at: Int, val entry: ServiceEntry) {
    val number: Int get() = at + 1

    fun placedIn(log: List<ServiceEntry>): NumberedEntry =
        if (log.getOrNull(at) == entry) this else copy(at = log.indexOf(entry).takeIf { it >= 0 } ?: at)

    companion object {
        fun all(log: List<ServiceEntry>): List<NumberedEntry> = log.mapIndexed(::NumberedEntry)

        fun of(log: List<ServiceEntry>?, number: Int): NumberedEntry? = log?.getOrNull(number - 1)?.let { NumberedEntry(number - 1, it) }
    }
}
