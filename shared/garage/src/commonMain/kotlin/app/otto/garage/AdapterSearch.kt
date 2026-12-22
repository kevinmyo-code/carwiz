package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

internal class AdapterSearch(
    private val radio: AdapterRadio,
    private val turn: Mutex,
    private val state: MutableStateFlow<ScanState>,
    private val sighted: (String) -> Unit,
    private val log: DebugLog,
) {
    private var running: Search? = null

    suspend fun search(target: CarId?, readRunning: () -> Boolean, pick: (List<NearbyAdapter>) -> NearbyAdapter?): SearchEnd = coroutineScope {
        val search = Search(async(start = CoroutineStart.LAZY) { searchFor(target, pick) })
        val refused = turn.withLock {
            val reading = readRunning()
            if (!reading) {
                cut(SearchCut.NewSearch)
                running = search
            }
            reading
        }
        if (refused) {
            search.job.cancel()
            log("search refused: a read is running")
            return@coroutineScope SearchEnd.CutShort(SearchCut.Read)
        }
        try {
            search.job.await()
        } catch (cancelled: CancellationException) {
            ensureActive()
            SearchEnd.CutShort(checkNotNull(search.cutBy) { "a search was cancelled by nobody" })
        } finally {
            withContext(NonCancellable) { turn.withLock { ended(search) } }
        }
    }

    private fun ended(search: Search) {
        if (running !== search) return
        running = null
        val callerLeft = search.job.isCancelled
        if (callerLeft && state.value is ScanState.Searching) state.value = ScanState.Idle
    }

    private suspend fun searchFor(target: CarId?, pick: (List<NearbyAdapter>) -> NearbyAdapter?): SearchEnd {
        val me = currentCoroutineContext().job
        val readiness = radio.readiness()
        log("search for ${target?.value}: radio $readiness")
        readiness.problem()?.let { return searchFailed(me, it, target) }
        var seen = emptyList<NearbyAdapter>()
        var picked: NearbyAdapter? = null
        withTimeoutOrNull(SEARCH_TIME) {
            radio.sightings()
                .runningFold(emptyMap<String, NearbyAdapter>()) { known, sighting ->
                    val before = known[sighting.address]
                    if (before == null) sighted(sighting.address)
                    if (before == null || (before.name == null && sighting.name != null)) log.write(LogTopic.Nearby, "seen ${sighting.address} ${sighting.name}")
                    known + (sighting.address to (sighting.takeIf { it.name != null } ?: before ?: sighting))
                }
                .transformWhile { known ->
                    seen = ranked(known.values)
                    writeIfRunning(me, ScanState.Searching(seen, target))
                    picked = pick(seen)
                    emit(Unit)
                    picked == null
                }
                .collect()
        }
        picked?.let {
            log("search picked ${it.address}")
            return SearchEnd.Picked(it)
        }
        log("search ended, found ${seen.size}, ${seen.count { it.looksLikeAdapter() }} named like an adapter")
        if (seen.isNotEmpty()) {
            writeIfRunning(me, ScanState.Seen(seen, target))
            return SearchEnd.Seen(seen)
        }
        return searchFailed(me, radio.readiness().problem() ?: ScanProblem.NoAdapterFound, target)
    }

    private suspend fun searchFailed(me: Job, problem: ScanProblem, target: CarId?): SearchEnd {
        log("failed: $problem")
        writeIfRunning(me, ScanState.Failed(problem, target))
        return SearchEnd.Failed(problem)
    }

    private suspend fun writeIfRunning(me: Job, next: ScanState) = turn.withLock {
        if (running?.job === me) state.value = next
    }

    fun cut(by: SearchCut) {
        val search = running ?: return
        log("search cut short by $by")
        search.cutBy = by
        search.job.cancel()
        running = null
    }

    private class Search(val job: Deferred<SearchEnd>) {
        var cutBy: SearchCut? = null
    }

    private fun ranked(adapters: Collection<NearbyAdapter>): List<NearbyAdapter> =
        adapters.sortedWith(compareByDescending<NearbyAdapter> { it.looksLikeAdapter() }.thenByDescending { it.name != null })

    private fun log(message: String) = log.write(LogTopic.Scan, message)

    private companion object {
        val SEARCH_TIME = 30.seconds
    }
}
