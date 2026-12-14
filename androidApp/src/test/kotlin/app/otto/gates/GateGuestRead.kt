package app.otto.gates

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.voice.CarCode
import app.otto.voice.FrameValue
import app.otto.voice.GuestRead
import app.otto.voice.GuestScan
import app.otto.voice.Measured
import app.otto.voice.StoredFrame
import kotlin.time.Instant

enum class GateGuestRead(val key: String, val read: GuestRead) {
    PacificaMisfire("pacifica_2019_p0300_frame", GuestRead.Read(pacificaScan)),
    AccordVin("accord_2016_vin", GuestRead.OwnCar("2016 Honda Accord", codes = emptyList())),
    ;

    companion object {
        const val ADAPTER = "OBDLink CX"

        fun of(key: String): GateGuestRead = requireNotNull(entries.firstOrNull { it.key == key }) {
            "no guest read preset $key; the presets are ${entries.joinToString { it.key }}"
        }
    }
}

private val misfire = CarCode("P0300", "Random/Multiple Cylinder Misfire Detected")

private val pacificaScan: GuestScan
    get() = GuestScan(
        at = Instant.parse("2026-12-13T12:00:00Z"),
        decoded = CarDetails("Chrysler", "Pacifica", 2019, Engine.Combustion(3.6, 6), Fuel.Gasoline),
        codes = listOf(misfire),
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
