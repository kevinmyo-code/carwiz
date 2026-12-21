package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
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

enum class ClearRefusal { NoAdapter, NoCar, AnotherCar, NotAnswering, NothingStored, Moving, SpeedUnknown, CarRefused }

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
    private val now: () -> Instant,
    private val refresh: suspend () -> Unit,
    private val log: DebugLog = DebugLog.Off,
) : ClearsCodes {
    private val oneClear = Mutex()

    override suspend fun check(): ClearGate = gateOn(shown = null)

    override suspend fun clear(): ClearRun = clearOn(shown = null)

    suspend fun check(car: CarId): ClearGate = gateOn(car)

    suspend fun clear(car: CarId): ClearRun = clearOn(car)

    private suspend fun gateOn(shown: CarId?): ClearGate = when (val start = start(shown)) {
        is Start.Shut -> start.gate
        is Start.Ready -> gate(start)
    }.also { log("clear check: $it") }

    private suspend fun clearOn(shown: CarId?): ClearRun = oneClear.withLock { runClear(shown) }

    private suspend fun runClear(shown: CarId?): ClearRun {
        val start = when (val start = start(shown)) {
            is Start.Shut -> return refused(start.gate.why)
            is Start.Ready -> start
        }
        val before = when (val gate = gate(start)) {
            is ClearGate.Shut -> return refused(gate.why)
            is ClearGate.Open -> gate.stored
        }
        val clear = withContext(NonCancellable) {
            val end = when (val answer = unlessLinkCloses { sent(start.adapter) } ?: CarAnswer.Ended(ClearEnd.Unconfirmed)) {
                CarAnswer.TurnedDown -> return@withContext null
                is CarAnswer.Ended -> answer.end
            }
            CodeClear(now(), before, end, start.car.odometers.current?.miles).also { clear ->
                garage.update { it.cleared(start.car.id, clear) }
                log("clear recorded on car ${start.car.id.value}: ${clear.end}")
            }
        } ?: return refused(ClearRefusal.CarRefused)
        withTimeoutOrNull(REFRESH_WITHIN) { refresh() } ?: log("the refresh after the clear did not finish within $REFRESH_WITHIN")
        return ClearRun.Sent(clear)
    }

    private suspend fun start(shown: CarId?): Start {
        val adapter = ready.value ?: return Start.Shut(ClearGate.Shut(ClearRefusal.NoAdapter))
        val saved = garage.load()
        val car = saved.ownCar?.takeIf { shown == null || it == shown }?.let(saved::car) ?: return Start.Shut(ClearGate.Shut(ClearRefusal.NoCar))
        return Start.Ready(adapter, saved, car)
    }

    private suspend fun gate(start: Start.Ready): ClearGate = unlessLinkCloses { openGate(start) } ?: ClearGate.Shut(ClearRefusal.NotAnswering)

    private suspend fun openGate(start: Start.Ready): ClearGate {
        val vin = (start.adapter.vin() as? Reading.Read)?.value
        if (vin != null && start.isAnotherCar(vin)) return ClearGate.Shut(ClearRefusal.AnotherCar)
        val stored = when (val read = start.adapter.codes(CodeKind.Stored)) {
            is Reading.NotRead -> return ClearGate.Shut(ClearRefusal.NotAnswering)
            is Reading.Read -> read.value.ifEmpty { return ClearGate.Shut(ClearRefusal.NothingStored) }
        }
        return when (val speed = start.adapter.live(LivePid.VehicleSpeed)) {
            is Reading.NotRead -> ClearGate.Shut(ClearRefusal.SpeedUnknown)
            is Reading.Read -> if (speed.value > 0) ClearGate.Shut(ClearRefusal.Moving) else ClearGate.Open(stored)
        }
    }

    private suspend fun sent(adapter: ReadyAdapter): CarAnswer {
        val reply = adapter.clearCodes()
        log("clear sent, the car answered $reply")
        val after = (adapter.codes(CodeKind.Stored) as? Reading.Read)?.value
        return when {
            after?.isEmpty() == true -> CarAnswer.Ended(ClearEnd.Cleared)
            reply == ClearReply.Refused -> CarAnswer.TurnedDown
            after == null -> CarAnswer.Ended(ClearEnd.Unconfirmed)
            reply is ClearReply.NotAnswered -> CarAnswer.TurnedDown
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

        data object TurnedDown : CarAnswer
    }

    private sealed interface Start {
        data class Shut(val gate: ClearGate.Shut) : Start

        data class Ready(val adapter: ReadyAdapter, val garage: Garage, val car: SavedCar) : Start {
            fun isAnotherCar(vin: Vin): Boolean = garage.carWith(vin)?.let { it.id != car.id } ?: (car.vin != null)
        }
    }

    private companion object {
        val REFRESH_WITHIN = 20.seconds
    }
}
