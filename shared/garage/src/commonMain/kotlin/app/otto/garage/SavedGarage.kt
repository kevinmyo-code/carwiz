package app.otto.garage

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SavedGarage(private val store: GarageStore) {
    private val lock = Mutex()
    private val current = MutableStateFlow<Garage?>(null)

    val garage: StateFlow<Garage?> = current.asStateFlow()

    suspend fun load() {
        lock.withLock { if (current.value == null) current.value = store.load() }
    }

    suspend fun update(change: (Garage) -> Garage) {
        edit { change(it) to Unit }
    }

    suspend fun <T> edit(change: (Garage) -> Pair<Garage, T>): T = lock.withLock {
        val (next, result) = change(current.value ?: store.load())
        store.save(next)
        current.value = next
        result
    }
}
