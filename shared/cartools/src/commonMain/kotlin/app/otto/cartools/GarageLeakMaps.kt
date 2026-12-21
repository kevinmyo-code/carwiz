package app.otto.cartools

import app.otto.garage.playbook.VacuumLeakMaps
import app.otto.model.CarDetails
import app.otto.voice.LeakMap

object GarageLeakMaps {
    fun of(car: CarDetails): LeakMap {
        val map = VacuumLeakMaps.of(car)
        val family = map.family ?: return LeakMap.ofAnyEngine(map.spots, map.source.links)
        return LeakMap(family.name, family.engine.plan, map.spots, map.source.links)
    }
}
