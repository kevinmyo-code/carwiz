package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DtcCode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ScanMiss { NoAdapter, NoAnswer, CodesNotRead, AnotherCar, VinNotRead }

enum class CodesStart { Scan, AskToClear }

sealed interface CodesStep {
    data object Idle : CodesStep

    data object Scanning : CodesStep

    data class ScanFailed(val why: ScanMiss) : CodesStep

    data object Checking : CodesStep

    data class Asking(val stored: List<DtcCode>) : CodesStep

    data object Clearing : CodesStep

    data class Refused(val why: ClearRefusal) : CodesStep

    data class Ended(val clear: CodeClear) : CodesStep
}

val CodesStep.busy: Boolean
    get() = this == CodesStep.Scanning || this == CodesStep.Checking || this == CodesStep.Clearing

class CodesPage internal constructor(
    val car: CarId,
    private val screen: CoroutineScope,
    private val app: CoroutineScope,
    private val scanNow: suspend (CarId) -> ScanNow,
    private val clearing: CodeClearer,
) {
    private val current = MutableStateFlow<CodesStep>(CodesStep.Idle)

    val step: StateFlow<CodesStep> = current.asStateFlow()

    fun start(start: CodesStart) = when (start) {
        CodesStart.Scan -> scan()
        CodesStart.AskToClear -> askToClear()
    }

    fun scan() = from(CodesStep.Scanning, CodesStep::resting, screen) { scanned(scanNow(car)) }

    fun askToClear() = from(CodesStep.Checking, CodesStep::resting, screen) {
        when (val gate = clearing.check(car)) {
            is ClearGate.Open -> CodesStep.Asking(gate.stored)
            is ClearGate.Shut -> CodesStep.Refused(gate.why)
        }
    }

    fun confirm() = from(CodesStep.Clearing, { it is CodesStep.Asking }, app) {
        when (val run = clearing.clear(car)) {
            is ClearRun.Sent -> CodesStep.Ended(run.clear)
            is ClearRun.Refused -> CodesStep.Refused(run.why)
        }
    }

    fun cancel() {
        val asking = current.value as? CodesStep.Asking ?: return
        current.compareAndSet(asking, CodesStep.Idle)
    }

    private fun from(working: CodesStep, allowed: (CodesStep) -> Boolean, scope: CoroutineScope, work: suspend () -> CodesStep) {
        val before = current.value
        if (!allowed(before) || !current.compareAndSet(before, working)) return
        scope.launch { current.value = work() }
    }

    private fun scanned(scan: ScanNow): CodesStep = when (scan) {
        is ScanNow.Filed -> if (scan.car == car) CodesStep.Idle else CodesStep.ScanFailed(ScanMiss.AnotherCar)
        ScanNow.NotFiled -> CodesStep.ScanFailed(ScanMiss.AnotherCar)
        ScanNow.VinNotRead -> CodesStep.ScanFailed(ScanMiss.VinNotRead)
        ScanNow.NoAdapter -> CodesStep.ScanFailed(ScanMiss.NoAdapter)
        ScanNow.NoAnswer -> CodesStep.ScanFailed(ScanMiss.NoAnswer)
        ScanNow.CodesNotRead -> CodesStep.ScanFailed(ScanMiss.CodesNotRead)
    }
}

private fun CodesStep.resting(): Boolean = !busy && this !is CodesStep.Asking
