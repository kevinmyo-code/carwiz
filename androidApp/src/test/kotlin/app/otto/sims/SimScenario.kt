package app.otto.sims

import app.otto.model.CarDetails
import app.otto.model.RepairKind
import app.otto.obd.DtcCode

enum class SimAdapter(val key: String) {
    Connected("connected"),
    PluggedIn("plugged_in"),
    Unplugged("unplugged"),
}

data class SimDiagnosis(val codes: Set<DtcCode>, val kinds: List<RepairKind>)

data class SimGarageCar(val name: String, val vinSaved: Boolean, val details: CarDetails, val odometerMiles: Int?, val diagnosis: SimDiagnosis?)

data class SimStep(val seconds: Int, val live: Map<SimPid, List<Double>>)

data class ServedCar(val car: SimCar, val traces: Map<String, List<SimStep>>)

data class SimTurn(val user: String, val carDoes: List<SimStep>, val expect: TurnExpect)

data class SimScenario(
    val name: String,
    val garage: SimGarageCar,
    val adapter: SimAdapter,
    val car: SimCar,
    val turns: List<SimTurn>,
    val after: List<AfterCheck>,
    val minPasses: Int?,
) {
    fun passesNeeded(runs: Int): Int = minPasses?.let { if (runs > it) it else maxOf(1, runs - 1) } ?: runs
}
