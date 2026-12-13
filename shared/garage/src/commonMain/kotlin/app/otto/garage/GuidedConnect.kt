package app.otto.garage

import app.otto.obd.Reading
import kotlin.concurrent.Volatile
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

class GuidedConnect(
    private val scope: CoroutineScope,
    private val scanning: Scanning,
    private val link: StateFlow<LinkState>,
    private val garage: SavedGarage,
    private val time: TimeSource.WithComparableMarks,
) {
    private val choosing = Mutex()
    private var attempt: Attempt? = null

    suspend fun connect(within: Duration): GuidedStep {
        val current = choosing.withLock { attempt?.takeIf { it.unheard() } ?: start().also { attempt = it } }
        val step = withTimeoutOrNull(within) { current.step.await() } ?: return GuidedStep.StillTrying(stage())
        choosing.withLock { if (attempt === current) attempt = null }
        return step
    }

    private fun start(): Attempt = Attempt(scope.async { run() })

    private fun stage(): GuidedStage = if (scanning.state.value is ScanState.ReadingCar) GuidedStage.Reading else GuidedStage.Searching

    private suspend fun run(): GuidedStep {
        val target = garage.load().selected
        val adapter = link.value.heldAdapter ?: find(target) ?: return searchEnded()
        scanning.read(adapter, target)
        return when (val state = scanning.state.value) {
            is ScanState.Found -> firstRead(adapter, checkNotNull(garage.load().car(state.car)?.scans?.lastOrNull()), state.car)
            is ScanState.NewCar -> firstRead(adapter, state.scan, car = null)
            is ScanState.Failed -> GuidedStep.Stopped(state.problem)
            else -> error("a read of ${adapter.address} ended in $state")
        }
    }

    private suspend fun find(target: CarId?): NearbyAdapter? = coroutineScope {
        val search = launch(start = CoroutineStart.UNDISPATCHED) { scanning.search(target) }
        val sighted = async { scanning.state.mapNotNull { it.likelyAdapter() }.first() }
        select {
            sighted.onAwait { it }
            search.onJoin { scanning.state.value.likelyAdapter() }
        }.also {
            search.cancel()
            sighted.cancel()
        }
    }

    private fun searchEnded(): GuidedStep = when (val state = scanning.state.value) {
        is ScanState.Failed -> GuidedStep.Stopped(state.problem)
        is ScanState.Searching -> GuidedStep.NoneLikely(state.adapters.size)
        else -> error("a search ended in $state")
    }

    private fun firstRead(adapter: NearbyAdapter, scan: Scan, car: CarId?): GuidedStep =
        if (scan.reads.stored is Reading.Read) GuidedStep.FirstRead(adapter, scan.reads.activeCodes(), car) else GuidedStep.CodesNotRead(adapter)

    private fun ScanState.likelyAdapter(): NearbyAdapter? = (this as? ScanState.Searching)?.adapters?.firstOrNull { it.looksLikeAdapter() }

    private inner class Attempt(val step: Deferred<GuidedStep>) {
        @Volatile private var finished: ComparableTimeMark? = null

        init {
            step.invokeOnCompletion { finished = time.markNow() }
        }

        fun unheard(): Boolean = finished.let { it == null || it.elapsedNow() < KEEP_UNHEARD }
    }

    private companion object {
        val KEEP_UNHEARD = 1.minutes
    }
}
