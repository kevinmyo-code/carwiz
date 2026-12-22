package app.otto.cartools

import app.otto.garage.AdapterPlace
import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.garage.LiveSample
import app.otto.garage.LiveStatus
import app.otto.garage.NearbyAdapter
import app.otto.garage.ScreenRead
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.obd.LivePid
import app.otto.obd.MonitorTests
import app.otto.obd.Reading
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

internal val checkedCar = CarId("civic")

internal class CheckedCar(details: CarDetails = CarDetails.None) {
    val garage = MutableStateFlow<Garage?>(Garage().add(checkedCar, "Civic").tell(checkedCar, details))
    val link = MutableStateFlow<LinkState>(connected)
    val place = MutableStateFlow<AdapterPlace>(AdapterPlace.PickedCar)
    val live = MutableStateFlow(CallLive.Off)
    val tests = MutableStateFlow<CallRead<MonitorTests>>(CallRead.NoAdapter)
    val held = mutableListOf<Set<ScreenRead>>()
    val calling = MutableStateFlow(false)
    var timesAskedAgain = 0

    val reads = CarCheckReads(
        garage,
        link,
        { place },
        live,
        tests,
        settledTests = { _, _ -> tests.first { it != CallRead.InProgress } },
        readTestsAgain = {
            timesAskedAgain++
            tests.value = CallRead.InProgress
        },
        readFor = {
            held += it
            try {
                awaitCancellation()
            } finally {
                held -= it
            }
        },
        onACall = calling,
        units = { Units.UsCustomary },
    )

    fun idles(totalTrim: Double, seconds: Int = 40) {
        val values = mapOf(
            LivePid.EngineSpeed to 700.0,
            LivePid.VehicleSpeed to 0.0,
            LivePid.CoolantTemperature to 90.0,
            LivePid.ShortTermFuelTrimBank1 to 0.0,
            LivePid.LongTermFuelTrimBank1 to totalTrim,
        )
        val start = TestTimeSource().markNow()
        live.value = CallLive(LiveStatus.Sampling(values.keys), values.mapValues { (_, value) -> List(seconds) { LiveSample(start + it.seconds, Reading.Read(value)) } })
    }

    companion object {
        val connected = LinkState.Connected(NearbyAdapter("00:11", "OBDLink CX"))
    }
}

internal val inTheAccord = AdapterPlace.GarageCar(Garage().add(CarId("accord"), "Accord").car(CarId("accord"))!!)

internal const val IN_THE_ACCORD = "the adapter is plugged into another car from the garage, the Accord, so it does not read this car"
