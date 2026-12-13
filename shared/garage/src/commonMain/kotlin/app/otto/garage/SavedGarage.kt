package app.otto.garage

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

class SavedGarage(private val store: GarageStore) {
    private val lock = Mutex()
    private val current = MutableStateFlow<Garage?>(null)
    private val loadProblems = MutableStateFlow<List<GarageProblem>>(emptyList())

    val garage: StateFlow<Garage?> = current.asStateFlow()
    val problems: StateFlow<List<GarageProblem>> = loadProblems.asStateFlow()

    suspend fun load(): Garage = lock.withLock { loaded() }

    fun dismissProblems() {
        loadProblems.value = emptyList()
    }

    suspend fun update(change: (Garage) -> Garage) {
        edit { change(it) to Unit }
    }

    suspend fun <T> edit(change: (Garage) -> Pair<Garage, T>): T = lock.withLock {
        val (next, result) = change(loaded())
        store.save(next)
        current.value = next
        result
    }

    suspend fun erase() {
        dismissProblems()
        val free = withTimeoutOrNull(ERASE_WAITS_AT_MOST) { lock.lock() }
        checkNotNull(free) { "the garage stayed busy for $ERASE_WAITS_AT_MOST, so it was not erased" }
        try {
            store.save(Garage())
            current.value = Garage()
        } finally {
            lock.unlock()
        }
    }

    private suspend fun loaded(): Garage = current.value ?: store.load().let { load ->
        loadProblems.value = load.problems
        current.value = load.garage
        load.garage
    }

    private companion object {
        val ERASE_WAITS_AT_MOST = 5.seconds
    }
}
