package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.ClearReply
import app.otto.obd.CodeKind
import app.otto.obd.DebugLog
import app.otto.obd.DtcCode
import app.otto.obd.LinkClosedException
import app.otto.obd.LivePid
import app.otto.obd.LogTopic
import app.otto.obd.ReadyAdapter
import app.otto.obd.Reading
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

enum class ClearRefusal { NoAdapter, NoCar, AnotherCar, CarUnknown, NotAnswering, NothingStored, Moving, SpeedUnknown, CarRefused }

sealed interface ClearGate {
    data class Open(val stored: List<DtcCode>) : ClearGate

    data class Shut(val why: ClearRefusal) : ClearGate
}

sealed interface ClearRun {
    data class Refused(val why: ClearRefusal) : ClearRun

    data class Sent(val clear: CodeClear) : ClearRun
}

interface ClearsCodes {
    suspend fun check(): ClearGate

    suspend fun clear(): ClearRun
}

class CodeClearer internal constructor(
    private val ready: StateFlow<ReadyAdapter?>,
    private val garage: SavedGarage,
    private val onAdapter: CarOnAdapter,
    private val now: () -> Instant,
    private val refresh: suspend (CarId) -> Unit,
    private val log: DebugLog = DebugLog.Off,
) : ClearsCodes {
    private val oneClear = Mutex()

    override suspend fun check(): ClearGate = gateOn(shown = null)

    override suspend fun clear(): ClearRun = clearOn(shown = null)

    suspend fun check(car: CarId): ClearGate = gateOn(car)

    suspend fun clear(car: CarId): ClearRun = clearOn(car)

    private suspend fun gateOn(shown: CarId?): ClearGate = when (val start = start(shown)) {
        is Start.Shut -> start.gate
        is Start.Ready -> shutIfLinkCloses { parkedGate(start) }
    }.also { log("clear check: $it") }

    private suspend fun clearOn(shown: CarId?): ClearRun = oneClear.withLock { runClear(shown) }

    private suspend fun runClear(shown: CarId?): ClearRun {
        val start = when (val start = start(shown)) {
            is Start.Shut -> return refused(start.gate.why)
            is Start.Ready -> start
        }
        val before = when (val gate = shutIfLinkCloses { codesGate(start) }) {
            is ClearGate.Shut -> return refused(gate.why)
            is ClearGate.Open -> gate.stored
        }
        val run = withContext(NonCancellable) {
            when (val answer = sent(start.adapter)) {
                is CarAnswer.NotCleared -> refused(answer.why)
                is CarAnswer.Ended -> ClearRun.Sent(recorded(start.car, before, answer.end))
            }
        }
        if (run is ClearRun.Sent) withTimeoutOrNull(REFRESH_WITHIN) { refresh(start.car.id) } ?: log("the refresh after the clear did not finish within $REFRESH_WITHIN")
        return run
    }

    private suspend fun recorded(car: SavedCar, before: List<DtcCode>, end: ClearEnd): CodeClear =
        CodeClear(now(), before, end, car.odometers.lastRead?.miles).also { clear ->
            garage.update { it.cleared(car.id, clear) }
            log("clear recorded on car ${car.id.value}: ${clear.end}")
        }

    private suspend fun start(shown: CarId?): Start {
        val adapter = ready.value ?: return Start.Shut(ClearGate.Shut(ClearRefusal.NoAdapter))
        val saved = garage.load()
        val car = saved.ownCar?.takeIf { shown == null || it == shown }?.let(saved::car) ?: return Start.Shut(ClearGate.Shut(ClearRefusal.NoCar))
        return Start.Ready(adapter, saved, car)
    }

    private suspend fun shutIfLinkCloses(gate: suspend () -> ClearGate): ClearGate = unlessLinkCloses(gate) ?: ClearGate.Shut(ClearRefusal.NotAnswering)

    private suspend fun codesGate(start: Start.Ready): ClearGate {
        onAdapter.answered(start.adapter.vin())
        if (onAdapter.place(start.garage) is AdapterPlace.AnotherCar) return ClearGate.Shut(ClearRefusal.AnotherCar)
        if (onAdapter.mayBeInAnotherCar(start.garage)) return ClearGate.Shut(ClearRefusal.CarUnknown)
        return when (val stored = start.adapter.codes(CodeKind.Stored)) {
            is Reading.NotRead -> ClearGate.Shut(ClearRefusal.NotAnswering)
            is Reading.Read if stored.value.isEmpty() -> ClearGate.Shut(ClearRefusal.NothingStored)
            is Reading.Read -> ClearGate.Open(stored.value)
        }
    }

    private suspend fun parkedGate(start: Start.Ready): ClearGate {
        val codes = codesGate(start)
        if (codes is ClearGate.Shut) return codes
        return when (val speed = start.adapter.live(LivePid.VehicleSpeed)) {
            is Reading.NotRead -> ClearGate.Shut(ClearRefusal.SpeedUnknown)
            is Reading.Read if speed.value > 0 -> ClearGate.Shut(ClearRefusal.Moving)
            is Reading.Read -> codes
        }
    }

    private suspend fun sent(adapter: ReadyAdapter): CarAnswer {
        val reply = unlessLinkCloses { adapter.clearCodes() }
        log("clear codes: $reply")
        return when (reply) {
            null -> CarAnswer.NotCleared(ClearRefusal.NotAnswering)
            ClearReply.Moving -> CarAnswer.NotCleared(ClearRefusal.Moving)
            is ClearReply.SpeedUnknown -> CarAnswer.NotCleared(ClearRefusal.SpeedUnknown)
            ClearReply.Accepted, ClearReply.Refused, is ClearReply.NotAnswered -> readBack(adapter, reply)
        }
    }

    private suspend fun readBack(adapter: ReadyAdapter, reply: ClearReply): CarAnswer {
        val after = (unlessLinkCloses { adapter.codes(CodeKind.Stored) } as? Reading.Read)?.value
        return when {
            after?.isEmpty() == true -> CarAnswer.Ended(ClearEnd.Cleared)
            reply == ClearReply.Refused -> CarAnswer.NotCleared(ClearRefusal.CarRefused)
            after == null -> CarAnswer.Ended(ClearEnd.Unconfirmed)
            reply is ClearReply.NotAnswered -> CarAnswer.NotCleared(ClearRefusal.CarRefused)
            else -> CarAnswer.Ended(ClearEnd.CameBack(after))
        }
    }

    private suspend fun <T> unlessLinkCloses(work: suspend () -> T): T? = try {
        work()
    } catch (_: LinkClosedException) {
        log("the link closed during a clear")
        null
    }

    private fun refused(why: ClearRefusal): ClearRun = ClearRun.Refused(why).also { log("clear refused: $why") }

    private fun log(message: String) = log.write(LogTopic.Garage, message)

    private sealed interface CarAnswer {
        data class Ended(val end: ClearEnd) : CarAnswer

        data class NotCleared(val why: ClearRefusal) : CarAnswer
    }

    private sealed interface Start {
        data class Shut(val gate: ClearGate.Shut) : Start

        data class Ready(val adapter: ReadyAdapter, val garage: Garage, val car: SavedCar) : Start
    }

    private companion object {
        val REFRESH_WITHIN = 20.seconds
    }
}
