package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.Reading
import app.otto.obd.SinceClearedAsk
import kotlin.concurrent.Volatile
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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

    suspend fun connect(within: Duration): GuidedStep = connect(within, ScanUse.Connect(scanning.onAdapter.connectTarget(garage.load())))

    suspend fun readGuest(within: Duration, sinceCleared: SinceClearedAsk): GuidedStep =
        scanning.onAdapter.ownCarInDoubt()?.let(GuidedStep::LastInOwnCar) ?: connect(within, ScanUse.Guest(sinceCleared))

    suspend fun forgetOwnRead() = choosing.withLock { if (attempt?.use is ScanUse.Connect) attempt = null }

    private suspend fun connect(within: Duration, use: ScanUse): GuidedStep {
        val current = choosing.withLock {
            attempt?.takeIf { it.unheard() && (it.use.sameReadAs(use) || it.switchedTo(garage.load().ownCar)) } ?: start(use).also { attempt = it }
        }
        val result = withTimeoutOrNull(within) { current.step.await() } ?: return GuidedStep.StillTrying(stage())
        forget(current)
        return result.getOrThrow()
    }

    private suspend fun forget(heard: Attempt) = choosing.withLock { if (attempt === heard) attempt = null }

    private fun start(use: ScanUse): Attempt = Attempt(
        use,
        scope.async {
            try {
                Result.success(run(use))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failed: Exception) {
                Result.failure(failed)
            }
        },
    )

    private fun ScanUse.sameReadAs(other: ScanUse): Boolean = if (this is ScanUse.Guest) other is ScanUse.Guest else this == other

    private fun stage(): GuidedStage = if (scanning.state.value is ScanState.ReadingCar) GuidedStage.Reading else GuidedStage.Searching

    private suspend fun run(use: ScanUse): GuidedStep {
        val since = scanning.onAdapter.callMark
        val picked = garage.load().ownCar
        if (use is ScanUse.Connect) (scanning.state.value as? ScanState.NewCar)?.takeIf { scanning.onAdapter.isStillIn(it) || link.value.heldAdapter == null }?.let { return needsName(link.value.heldAdapter, it.scan) }
        val held = link.value.heldAdapter ?: return when (val found = searched(use)) {
            is SearchEnd.Picked -> stepOf(found.adapter, scanning.read(found.adapter, use, since), use, picked)
            is SearchEnd.Seen -> GuidedStep.NoneLikely(found.adapters.size)
            is SearchEnd.Failed -> GuidedStep.Stopped(found.problem)
            is SearchEnd.CutShort -> GuidedStep.CutShort(found.by)
        }
        val end = scanning.read(held, use, since)
        val another = if (end == ReadEnd.Failed(ScanProblem.CouldNotConnect)) withTimeoutOrNull(FIND_ANOTHER_WITHIN) { searched(use, held) } as? SearchEnd.Picked else null
        return if (another == null) stepOf(held, end, use, picked) else stepOf(another.adapter, scanning.read(another.adapter, use, since), use, picked)
    }

    private suspend fun searched(use: ScanUse, held: NearbyAdapter? = null): SearchEnd = coroutineScope {
        val dongles = scanning.onAdapter.donglesNow
        val picked = garage.load().ownCar
        val sighted = MutableStateFlow(emptyList<NearbyAdapter>())
        val searching = async {
            val end = scanning.search(use.target) { seen ->
                sighted.value = seen
                dongles.pickAtOnce(seen, picked, held)
            }
            if (end is SearchEnd.Seen) dongles.pickAfterAll(end.adapters, held)?.let(SearchEnd::Picked) ?: end else end
        }
        val settling = async {
            sighted.first { dongles.pickAfterAll(it, held) != null }
            delay(BETTER_ONE_WITHIN)
            SearchEnd.Picked(sighted.map { dongles.pickAfterAll(it, held) }.filterNotNull().first())
        }
        val returning = async {
            link.first { held != null && it is LinkState.Connected && it.adapter.isSameAs(held) }
            SearchEnd.Picked(checkNotNull(held))
        }
        val attempts = listOf(searching, settling, returning)
        val end = select { attempts.forEach { attempt -> attempt.onAwait { it } } }
        attempts.forEach { it.cancelAndJoin() }
        end
    }

    private fun stepOf(adapter: NearbyAdapter, end: ReadEnd, use: ScanUse, picked: CarId?): GuidedStep =
        when (end) {
            is ReadEnd.Filed -> if (use is ScanUse.Guest) GuidedStep.OwnCar(adapter, end.car, end.scan.storedCodes()) else firstRead(adapter, end.scan, end.car, picked)
            is ReadEnd.Unfiled -> needsName(adapter, end.scan)
            is ReadEnd.Looked -> GuidedStep.Looked(adapter, end.scan, end.decode)
            is ReadEnd.Failed -> GuidedStep.Stopped(end.problem)
        }

    private fun firstRead(adapter: NearbyAdapter, scan: Scan, car: CarId, picked: CarId?): GuidedStep =
        scan.storedCodes()?.let { GuidedStep.FirstRead(adapter, it, car, switchedCar = picked != null && picked != car) } ?: GuidedStep.CodesNotRead(adapter)

    private fun needsName(adapter: NearbyAdapter?, scan: Scan): GuidedStep = GuidedStep.NeedsName(adapter, scan.storedCodes(), scanning.onAdapter.place() as? AdapterPlace.UnknownCar)

    private fun Scan.storedCodes(): List<ActiveCode>? = if (reads.stored is Reading.Read) reads.activeCodes() else null

    private inner class Attempt(val use: ScanUse, val step: Deferred<Result<GuidedStep>>) {
        @Volatile private var finished: ComparableTimeMark? = null

        init {
            step.invokeOnCompletion { finished = time.markNow() }
        }

        fun unheard(): Boolean = finished.let { it == null || it.elapsedNow() < KEEP_UNHEARD }

        suspend fun switchedTo(car: CarId?): Boolean =
            finished != null && (step.await().getOrNull() as? GuidedStep.FirstRead)?.let { it.switchedCar && it.car == car } == true
    }

    private companion object {
        val KEEP_UNHEARD = 1.minutes
        val BETTER_ONE_WITHIN = 3.seconds
        val FIND_ANOTHER_WITHIN = 12.seconds
    }
}
