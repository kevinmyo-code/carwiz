package app.otto.cartools

import app.otto.garage.playbook.VacuumLeakMaps
import app.otto.model.CarDetails
import app.otto.voice.LeakMap

internal fun leakMapOf(car: CarDetails): LeakMap = VacuumLeakMaps.of(car).let { LeakMap(it.engine, it.layout, it.turbo, it.spots, it.source.links) }
