package app.otto.garage.guide

import app.otto.garage.playbook.CarMatch
import app.otto.garage.playbook.civicCar
import app.otto.garage.playbook.delSol

internal fun integraFour(years: IntRange) = CarMatch("Acura", setOf("Integra"), years, liters = 1.8)

internal val HONDA_1990S_FOURS = listOf(civicCar(1992..2000, 1.6), delSol(1993..1997, 1.6), integraFour(1992..2001))

internal const val JACK_STANDS_ONLY = "Never get under the car on a jack alone. Use jack stands."
