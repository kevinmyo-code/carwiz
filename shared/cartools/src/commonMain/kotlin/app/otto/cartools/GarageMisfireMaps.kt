package app.otto.cartools

import app.otto.garage.playbook.EngineFamilies
import app.otto.garage.playbook.MisfireCounts
import app.otto.garage.playbook.MisfireTally
import app.otto.garage.playbook.misfireSpot
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.MisfireSpot
import app.otto.model.ScanHistory
import app.otto.obd.DtcCode
import app.otto.voice.CountSpan
import app.otto.voice.MisfireCount
import app.otto.voice.MisfireEngine
import app.otto.voice.MisfireMap

object GarageMisfireMaps {
    fun of(code: DtcCode, car: CarDetails, counts: MisfireCounts, history: ScanHistory<DtcCode>?): MisfireMap? =
        misfireSpot(code, counts, history)?.let { spot -> MisfireMap(code.value, spot, engine(car, spot), count(counts, spot)) }

    private fun engine(car: CarDetails, spot: MisfireSpot): MisfireEngine {
        val family = EngineFamilies.of(car)?.takeIf { family -> spot.cylinders.all { family.engine.seatOf(it) != null } }
        return family?.let { MisfireEngine.Known(it.name, it.engine) } ?: MisfireEngine.Unmapped((car.engine as? Engine.Combustion)?.cylinders)
    }

    private fun count(counts: MisfireCounts, spot: MisfireSpot): MisfireCount? =
        listOf(CountSpan.ThisDrive to MisfireTally.thisDrive(counts), CountSpan.LastTenDrives to MisfireTally.lastTenDrives(counts))
            .firstOrNull { (_, tally) -> tally != null && tally.misfiring == spot.now }
            ?.let { (span, tally) -> tally?.let { MisfireCount(span, it.byCylinder) } }
}
