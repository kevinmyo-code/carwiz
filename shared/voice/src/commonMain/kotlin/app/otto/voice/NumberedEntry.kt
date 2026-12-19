package app.otto.voice

import app.otto.model.ServiceEntry

data class NumberedEntry(val at: Int, val entry: ServiceEntry) {
    val number: Int get() = at + 1

    companion object {
        fun all(log: List<ServiceEntry>): List<NumberedEntry> = log.mapIndexed(::NumberedEntry)

        fun of(log: List<ServiceEntry>?, number: Int): NumberedEntry? = log?.getOrNull(number - 1)?.let { NumberedEntry(number - 1, it) }
    }
}
