package app.otto.sims

import app.otto.model.CarDetails
import app.otto.model.RepairKind
import app.otto.obd.DtcCode
import app.otto.voice.ModelEvent
import java.io.File

enum class SimAdapter(val key: String) {
    Connected("connected"),
    PluggedIn("plugged_in"),
    Unplugged("unplugged"),
}

enum class SimPlug(val key: String) {
    Unplugged("unplugged"),
    InUsersCar("plugged_in"),
    InGuestCar("in_guest_car"),
}

data class SimDiagnosis(val codes: Set<DtcCode>, val kinds: List<RepairKind>)

data class SimGarageCar(val name: String, val vinSaved: Boolean, val details: CarDetails, val odometerMiles: Int?, val diagnosis: SimDiagnosis?)

data class SimStep(val seconds: Int, val live: Map<SimPid, List<Double>>, val plug: SimPlug? = null)

data class ServedCar(val car: SimCar, val traces: Map<String, List<SimStep>>)

sealed interface SimSaid {
    data class Words(val text: String) : SimSaid

    data class Photo(val file: File) : SimSaid
}

data class SimTurn(
    val said: SimSaid,
    val carDoes: List<SimStep>,
    val expect: TurnExpect,
    val interruptAfterChars: Int? = null,
    val afterLookup: Boolean = false,
    val scripted: List<List<ModelEvent>>? = null,
)

data class SimDrive(val daysAgo: Int, val minutes: Int, val codesSet: List<DtcCode>, val readings: Map<SimPid, List<Double>>)

data class SimConsult(val answer: String, val takesMillis: Long)

data class SimScenario(
    val name: String,
    val garage: SimGarageCar,
    val adapter: SimAdapter,
    val car: SimCar,
    val turns: List<SimTurn>,
    val after: List<AfterCheck>,
    val minPasses: Int?,
    val guestCar: SimCar? = null,
    val drives: List<SimDrive> = emptyList(),
    val consult: SimConsult? = null,
) {
    val scripted: Boolean get() = turns.all { it.scripted != null }

    fun passesNeeded(runs: Int): Int = minPasses?.let { if (runs > it) it else maxOf(1, runs - 1) } ?: runs
}
