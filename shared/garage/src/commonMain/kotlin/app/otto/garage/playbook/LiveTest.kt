package app.otto.garage.playbook

import app.otto.garage.CallLive
import app.otto.garage.LiveStatus
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout

sealed class LiveTest {
    abstract val steps: List<Segment>

    internal abstract fun needs(supported: Set<LivePid>, layout: OxygenSensorLayout): Needs

    internal abstract fun findings(runs: Map<Segment, List<Frame>>, needed: Set<LivePid>, layout: OxygenSensorLayout): List<BankFinding>

    fun result(live: CallLive): LiveTestResult {
        val supported = when (val status = live.status) {
            LiveStatus.NoCall, LiveStatus.NoAdapter -> return cannotRun(CannotRunWhy.NoAdapter)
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
        if (coolant < WARM_AT_LEAST_CELSIUS) return LiveTestResult.NotWarm(coolant)
        val runs = steps.mapNotNull { step -> frames.lastRun(step, needed)?.let { step to it } }.toMap()
        val missing = steps.filter { it !in runs }
        if (missing.isNotEmpty()) return LiveTestResult.StepsMissing(missing)
        return LiveTestResult.Verdict(findings(runs, needed, live.oxygenSensors))
    }

    companion object {
        const val WARM_AT_LEAST_CELSIUS = 70.0
        private val ALWAYS_NEEDED = setOf(LivePid.EngineSpeed, LivePid.CoolantTemperature)
    }
}

internal sealed interface Needs {
    data class Blocked(val why: CannotRunWhy) : Needs

    data class Pids(val pids: Set<LivePid>) : Needs
}

private fun cannotRun(why: CannotRunWhy) = LiveTestResult.CannotRun(why)
