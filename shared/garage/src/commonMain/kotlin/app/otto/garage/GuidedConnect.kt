package app.otto.garage

import app.otto.obd.Reading
import kotlin.concurrent.Volatile
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.StateFlow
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
        val result = withTimeoutOrNull(within) { current.step.await() } ?: return GuidedStep.StillTrying(stage())
        forget(current)
        return result.getOrThrow()
    }

    private suspend fun forget(heard: Attempt) = choosing.withLock { if (attempt === heard) attempt = null }

    private fun start(): Attempt = Attempt(
        scope.async {
            try {
                Result.success(run())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failed: Exception) {
                Result.failure(failed)
            }
        },
    )

    private fun stage(): GuidedStage = if (scanning.state.value is ScanState.ReadingCar) GuidedStage.Reading else GuidedStage.Searching

    private suspend fun run(): GuidedStep {
        val target = garage.load().selected
        val adapter = link.value.heldAdapter ?: when (val end = scanning.search(target) { seen -> seen.firstOrNull { it.looksLikeAdapter() } }) {
            is SearchEnd.Picked -> end.adapter
            is SearchEnd.Seen -> return GuidedStep.NoneLikely(end.adapters.size)
            is SearchEnd.Failed -> return GuidedStep.Stopped(end.problem)
            is SearchEnd.CutShort -> return GuidedStep.CutShort(end.by)
        }
        return when (val end = scanning.read(adapter, target)) {
            is ReadEnd.Filed -> firstRead(adapter, end.scan, end.car)
            is ReadEnd.Unfiled -> firstRead(adapter, end.scan, car = null)
            is ReadEnd.Failed -> GuidedStep.Stopped(end.problem)
        }
    }

    private fun firstRead(adapter: NearbyAdapter, scan: Scan, car: CarId?): GuidedStep =
        if (scan.reads.stored is Reading.Read) GuidedStep.FirstRead(adapter, scan.reads.activeCodes(), car) else GuidedStep.CodesNotRead(adapter)

    private inner class Attempt(val step: Deferred<Result<GuidedStep>>) {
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
