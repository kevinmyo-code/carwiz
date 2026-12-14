package app.otto.gates

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.voice.AdapterSeen
import app.otto.voice.CarSetup
import app.otto.voice.CarSnapshot
import app.otto.voice.OdometerFacts
import kotlin.time.Instant

enum class GateCar(val key: String, val snapshot: CarSnapshot, val adapter: AdapterSeen) {
    AccordSetUp("accord_2016_setup", accord(Engine.Combustion(2.4, 4), notKnown = emptyList()), AdapterSeen.Before),
    AccordNoEngine("accord_2016_no_engine", accord(engine = null, notKnown = listOf(CriticalDetail.Engine)), AdapterSeen.Before),
    ;

    companion object {
        fun of(key: String): GateCar = requireNotNull(entries.firstOrNull { it.key == key }) {
            "no car preset $key; the presets are ${entries.joinToString { it.key }}"
        }
    }
}

private val TOLD_ON = Instant.parse("2026-12-10T12:00:00Z")
private val CALL_ON = Instant.parse("2026-12-13T12:00:00Z")

private fun accord(engine: Engine?, notKnown: List<CriticalDetail>) = CarSnapshot.NotScanned(
    "2016 Honda Accord",
    CarSetup(
        CarDetails("HONDA", "Accord", 2016, engine, Fuel.Gasoline),
        OdometerFacts(OdometerReadings.of(OdometerReading(Miles(88_400), TOLD_ON, OdometerSource.Told)), CALL_ON),
        gaps = emptyList(),
        notKnown = notKnown,
        quickCheckOfferDue = false,
    ),
)
