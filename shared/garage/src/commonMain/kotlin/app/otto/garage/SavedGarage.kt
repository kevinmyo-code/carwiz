package app.otto.garage

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SavedGarage(private val store: GarageStore) {
    private val lock = Mutex()
    private val current = MutableStateFlow<Garage?>(null)
    private val loadProblems = MutableStateFlow<List<GarageProblem>>(emptyList())

    val garage: StateFlow<Garage?> = current.asStateFlow()
    val problems: StateFlow<List<GarageProblem>> = loadProblems.asStateFlow()

    suspend fun load() {
        lock.withLock { loaded() }
    }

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

    private suspend fun loaded(): Garage = current.value ?: store.load().let { load ->
        loadProblems.value = load.problems
        current.value = load.garage
        load.garage
    }
}
