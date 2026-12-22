package app.otto.gates

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Vin
import app.otto.voice.CarCode
import app.otto.voice.FrameValue
import app.otto.voice.GuestRead
import app.otto.voice.GuestScan
import app.otto.voice.GuestVin
import app.otto.voice.Measured
import app.otto.voice.MonitorTally
import app.otto.voice.PrePurchaseRead
import app.otto.voice.StoredFrame
import app.otto.voice.VinLookup
import kotlin.time.Instant

enum class GateGuestRead(val key: String, val read: GuestRead) {
    PacificaMisfire("pacifica_2019_p0300_frame", GuestRead.Read(pacificaScan)),
    AccordVin("accord_2016_vin", GuestRead.OwnCar(CarId("accord"), "2016 Honda Accord", codes = emptyList())),
    CamryRecentlyCleared("camry_2017_recently_cleared", GuestRead.Read(camryScan(codes = emptyList(), recentlyCleared))),
    CamryPermanentP0420("camry_2017_permanent_p0420", GuestRead.Read(camryScan(codes = listOf(catalyst), permanentCatalyst))),
    ;

    companion object {
        const val ADAPTER = "OBDLink CX"

        fun of(key: String): GateGuestRead = requireNotNull(entries.firstOrNull { it.key == key }) {
            "no guest read preset $key; the presets are ${entries.joinToString { it.key }}"
        }
    }
}

private fun lookedUp(vin: String, details: CarDetails) = GuestVin.LookedUp(checkNotNull(Vin.parse(vin)), VinLookup.Decoded(details))

private val misfire = CarCode("P0300", "Random/Multiple Cylinder Misfire Detected")

private val pacificaScan: GuestScan
    get() = GuestScan(
        at = Instant.parse("2026-12-13T12:00:00Z"),
        vin = lookedUp("2C4RC1BG0KR000001", CarDetails("Chrysler", "Pacifica", 2019, Engine.Combustion(3.6, 6), Fuel.Gasoline)),
        codes = listOf(misfire),
        storedCodesRead = true,
        notRead = emptyList(),
        frame = StoredFrame.Frame(
            misfire.code,
            misfire.meaning,
            listOf(
                FrameValue("engine speed", "rpm", 0, Measured.Value(690.0)),
                FrameValue("vehicle speed", "mph", 0, Measured.Value(0.0)),
                FrameValue("engine load", "%", 1, Measured.Value(27.5)),
                FrameValue("coolant temperature", "°F", 0, Measured.Value(61.0)),
                FrameValue("short term fuel trim bank 1", "%", 1, Measured.Value(3.1), signed = true),
            ),
            notInFrame = listOf("timing advance"),
        ),
        odometerKilometres = Measured.Failed("the car does not report its odometer"),
    )

private val catalyst = CarCode("P0420", "Catalyst System Efficiency Below Threshold Bank 1")

private val recentlyCleared = PrePurchaseRead(
    stored = emptyList(),
    permanent = emptyList(),
    kilometresSinceCleared = Measured.Value(12.0),
    warmUpsSinceCleared = Measured.Value(3.0),
    monitors = MonitorTally(incomplete = 3, supported = 8),
)

private val permanentCatalyst = PrePurchaseRead(
    stored = emptyList(),
    permanent = listOf(catalyst),
    kilometresSinceCleared = Measured.Value(850.0),
    warmUpsSinceCleared = Measured.Value(40.0),
    monitors = MonitorTally(incomplete = 1, supported = 8),
)

private fun camryScan(codes: List<CarCode>, read: PrePurchaseRead) = GuestScan(
    at = Instant.parse("2026-12-13T12:00:00Z"),
    vin = lookedUp("4T1BF1FK0HU000001", CarDetails("Toyota", "Camry", 2017, Engine.Combustion(2.5, 4), Fuel.Gasoline)),
    codes = codes,
    storedCodesRead = true,
    notRead = emptyList(),
    frame = StoredFrame.NoneStored,
    odometerKilometres = Measured.Value(112_654.0),
    prePurchase = read,
)
