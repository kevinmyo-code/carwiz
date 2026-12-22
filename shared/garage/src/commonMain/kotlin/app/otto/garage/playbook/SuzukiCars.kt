package app.otto.garage.playbook

import app.otto.model.Fuel
import app.otto.model.Induction

private const val SPORT = "Swift Sport"
private val SWIFT_OR_SPORT = setOf("Swift", SPORT)
private val ZC33S_NAMES = setOf("Swift Sport ZC33S", "ZC33S")
private val TURBO = Induction.Turbocharged

internal val ZC31S = listOf(
    CarMatch("Suzuki", setOf(SPORT, "Swift Sport ZC31S", "ZC31S"), 2005..2011),
)

internal val ZC32S = listOf(
    CarMatch("Suzuki", setOf(SPORT), 2012..2016),
    CarMatch("Suzuki", setOf("Swift Sport ZC32S", "ZC32S"), 2012..2017),
    CarMatch("Suzuki", SWIFT_OR_SPORT, 2012..2017, liters = 1.6),
)

internal val ZC33S = listOf(
    CarMatch("Suzuki", setOf(SPORT), 2018..2025),
    CarMatch("Suzuki", ZC33S_NAMES, 2017..2025),
    CarMatch("Suzuki", setOf(SPORT), 2017..2025, liters = 1.4),
    CarMatch("Suzuki", setOf("Swift"), 2017..2025, liters = 1.4, induction = TURBO),
)

internal val ZC33S_WITHOUT_THE_HYBRID = listOf(
    CarMatch("Suzuki", setOf(SPORT), 2018..2019),
    CarMatch("Suzuki", ZC33S_NAMES, 2017..2019),
    CarMatch("Suzuki", setOf(SPORT), 2017..2019, liters = 1.4),
    CarMatch("Suzuki", setOf("Swift"), 2017..2019, liters = 1.4, induction = TURBO),
    CarMatch("Suzuki", setOf(SPORT) + ZC33S_NAMES, 2020..2025, fuel = Fuel.Gasoline),
    CarMatch("Suzuki", setOf("Swift"), 2020..2025, liters = 1.4, fuel = Fuel.Gasoline, induction = TURBO),
)
