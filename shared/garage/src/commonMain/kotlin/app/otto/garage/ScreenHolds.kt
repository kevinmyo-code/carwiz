package app.otto.garage

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

enum class ScreenRead { LiveValues, MonitorTests }

internal class ScreenHolds {
    private val held = MutableStateFlow(emptyMap<ScreenRead, Int>())

    fun isHeld(read: ScreenRead): Flow<Boolean> = held.map { it.count(read) > 0 }.distinctUntilChanged()

    suspend fun holdOpen(reads: Set<ScreenRead>): Nothing {
        take(reads)
        try {
            awaitCancellation()
        } finally {
            release(reads)
        }
    }

    fun take(reads: Set<ScreenRead>) = held.update { it + reads.associateWith { read -> it.count(read) + 1 } }

    fun release(reads: Set<ScreenRead>) = held.update { it + reads.associateWith { read -> it.count(read) - 1 } }

    private fun Map<ScreenRead, Int>.count(read: ScreenRead): Int = this[read] ?: 0
}
