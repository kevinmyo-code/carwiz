package app.otto.garage.playbook

import app.otto.obd.LivePid
import app.otto.obd.LiveUnit
import app.otto.obd.Reading

sealed interface LiveTestResult {
    data class CannotRun(val why: CannotRunWhy) : LiveTestResult

    data class NotWarm(val coolantCelsius: Double) : LiveTestResult

    data class StepsMissing(val missing: List<Segment>) : LiveTestResult

    data class Verdict(val findings: List<BankFinding>) : LiveTestResult
}

sealed interface CannotRunWhy {
    data object NoAdapter : CannotRunWhy

    data object Starting : CannotRunWhy

    data class CarSilent(val reason: Reading.NotRead) : CannotRunWhy

    data object NothingSupported : CannotRunWhy

    data class NotSupported(val pids: List<LivePid>) : CannotRunWhy

    data object SensorLayoutUnknown : CannotRunWhy

    data object NoOxygenSensorPair : CannotRunWhy

    data object NothingReadYet : CannotRunWhy

    data class SensorNotNarrowband(val bank: Int, val sensor: Int) : CannotRunWhy
}

sealed interface Finding {
    val said: String
}

data class BankFinding(val bank: Int?, val finding: Finding, val measured: List<Measure>)

data class Measure(val name: String, val value: Double, val unit: LiveUnit?)
