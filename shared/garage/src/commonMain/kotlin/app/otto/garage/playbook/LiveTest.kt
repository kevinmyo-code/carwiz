package app.otto.garage.playbook

import app.otto.garage.CallLive
import app.otto.garage.LiveStatus
import app.otto.model.CarDetails
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout

sealed class LiveTest {
    abstract val steps: List<Segment>

    open val preparation: Preparation = Preparation.WarmEngine(WARM_AT_LEAST_CELSIUS)

    internal abstract fun needs(supported: Set<LivePid>, layout: OxygenSensorLayout): Needs

    internal abstract fun findings(runs: Map<Segment, List<Frame>>, needed: Set<LivePid>, seen: Seen): List<BankFinding>

    fun result(live: CallLive, misfires: MisfireCounts, car: CarDetails = CarDetails.None): LiveTestResult {
        val supported = when (val status = live.status) {
            LiveStatus.Off, LiveStatus.NoAdapter -> return cannotRun(CannotRunWhy.NoAdapter)
            LiveStatus.Asking -> return cannotRun(CannotRunWhy.Starting)
            is LiveStatus.CarSilent -> return cannotRun(CannotRunWhy.CarSilent(status.reason))
            LiveStatus.NothingSupported -> return cannotRun(CannotRunWhy.NothingSupported)
            is LiveStatus.Sampling -> status.supported
        }
        val needed = when (val needs = needs(supported, live.oxygenSensors)) {
            is Needs.Blocked -> return cannotRun(needs.why)
            is Needs.Pids -> needs.pids + ALWAYS_NEEDED
        }
        val notSupported = LivePid.entries.filter { it in needed && it !in supported }
        if (notSupported.isNotEmpty()) return cannotRun(CannotRunWhy.NotSupported(notSupported))
        val frames = frames(live.samples, needed)
        val coolant = frames.lastOrNull { LivePid.CoolantTemperature in it.values }?.get(LivePid.CoolantTemperature)
            ?: return cannotRun(CannotRunWhy.NothingReadYet)
        val warmFloor = (preparation as? Preparation.WarmEngine)?.coolantCelsius
        if (warmFloor != null && coolant < warmFloor) return LiveTestResult.NotWarm(coolant)
        val runs = steps.mapNotNull { step -> frames.lastRun(step, needed, warmFloor)?.let { step to it } }.toMap()
        val missing = steps.filter { it !in runs }
        if (missing.isNotEmpty()) return LiveTestResult.StepsMissing(missing)
        return LiveTestResult.Verdict(findings(runs, needed, Seen(live.oxygenSensors, misfires, car, supported)))
    }

    companion object {
        const val WARM_AT_LEAST_CELSIUS = 70.0
        private val ALWAYS_NEEDED = setOf(LivePid.EngineSpeed, LivePid.CoolantTemperature)
    }
}

sealed interface Preparation {
    data class WarmEngine(val coolantCelsius: Double) : Preparation

    data class DriveFirst(val minutes: Int) : Preparation

    data object EngineRunning : Preparation
}

internal data class Seen(val layout: OxygenSensorLayout, val misfires: MisfireCounts, val car: CarDetails, val supported: Set<LivePid>) {
    val reportsAirflow: Boolean get() = LivePid.MassAirFlow in supported
}

internal sealed interface Needs {
    data class Blocked(val why: CannotRunWhy) : Needs

    data class Pids(val pids: Set<LivePid>) : Needs
}

private fun cannotRun(why: CannotRunWhy) = LiveTestResult.CannotRun(why)
