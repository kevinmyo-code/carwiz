package app.otto.garage

import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.coroutines.cancellation.CancellationException
import kotlin.jvm.JvmInline
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

@JvmInline
value class EraseMark internal constructor(internal val erasesAsked: Int)

class SavedGarage(private val store: GarageStore, private val log: DebugLog = DebugLog.Off) {
    private val lock = Mutex()
    private val current = MutableStateFlow<Garage?>(null)
    private val loadProblems = MutableStateFlow<List<GarageProblem>>(emptyList())
    private val erasesAsked = MutableStateFlow(0)
    private var erasesDone = 0
    private var unwritten = false
    private val failedSaves = MutableStateFlow<Long?>(null)
    private var savesFailed = 0L

    val garage: StateFlow<Garage?> = current.asStateFlow()
    val problems: StateFlow<List<GarageProblem>> = loadProblems.asStateFlow()
    val notSaved: StateFlow<Long?> = failedSaves.asStateFlow()

    suspend fun load(): Garage = locked { loaded() }

    fun dismissProblems() {
        loadProblems.value = emptyList()
    }

    fun notSavedShown(shown: Long) {
        failedSaves.compareAndSet(shown, null)
    }

    suspend fun update(change: (Garage) -> Garage) {
        edit { change(it) to Unit }
    }

    suspend fun <T> edit(change: (Garage) -> Pair<Garage, T>): T = locked { saved(change) }

    fun eraseMark(): EraseMark = EraseMark(erasesAsked.value)

    suspend fun <T> editUnlessErasedSince(mark: EraseMark, change: (Garage) -> Pair<Garage, T>): T? = locked {
        if (erasesAsked.value == mark.erasesAsked) return@locked saved(change)
        log.write(LogTopic.Garage, "a garage save from a read that began before the erase was dropped")
        null
    }

    suspend fun erase() {
        erasesAsked.update { it + 1 }
        dismissProblems()
        var held = false
        withTimeoutOrNull(ERASE_WAITS_AT_MOST) {
            lock.lock()
            held = true
        }
        check(held) { "the garage stayed busy for $ERASE_WAITS_AT_MOST, so it was not erased" }
        try {
            eraseNow()
        } finally {
            lock.unlock()
        }
    }

    private suspend fun <T> locked(work: suspend () -> T): T = lock.withLock {
        withContext(NonCancellable) {
            if (eraseOwed()) eraseNow()
            work()
        }
    }

    private suspend fun <T> saved(change: (Garage) -> Pair<Garage, T>): T {
        val before = loaded()
        val (next, result) = change(before)
        val changed = next != before
        if (changed || unwritten) unwritten = !written(next, tellUser = changed)
        if (eraseOwed()) eraseAgain("save") else current.value = next
        return result
    }

    private suspend fun written(garage: Garage, tellUser: Boolean): Boolean = try {
        store.save(garage)
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.write(LogTopic.Garage, "the garage was not written, so it is kept in memory until the next save: ${e::class.simpleName} ${e.message}")
        if (tellUser) failedSaves.value = ++savesFailed
        false
    }

    private fun eraseOwed() = erasesDone != erasesAsked.value

    private suspend fun eraseAgain(what: String) {
        log.write(LogTopic.Garage, "a garage $what that began before the erase was erased again")
        eraseNow()
    }

    private suspend fun eraseNow() {
        val asked = erasesAsked.value
        store.save(Garage())
        unwritten = false
        current.value = Garage()
        loadProblems.value = emptyList()
        erasesDone = asked
    }

    private suspend fun loaded(): Garage {
        current.value?.let { return it }
        val load = store.load()
        if (eraseOwed()) {
            eraseAgain("load")
            return Garage()
        }
        loadProblems.value = load.problems
        current.value = load.garage
        return load.garage
    }

    private companion object {
        val ERASE_WAITS_AT_MOST = 5.seconds
    }
}
