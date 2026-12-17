package app.otto.sims

import app.otto.model.CarDetails

enum class SimAdapter(val key: String) {
    Connected("connected"),
    PluggedIn("plugged_in"),
    Unplugged("unplugged"),
}

data class SimGarageCar(val name: String, val vinSaved: Boolean, val details: CarDetails, val odometerMiles: Int?)

data class SimStep(val seconds: Int, val live: Map<SimPid, List<Double>>)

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
