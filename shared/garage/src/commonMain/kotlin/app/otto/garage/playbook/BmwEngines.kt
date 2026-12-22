package app.otto.garage.playbook

import app.otto.model.CylinderOrder
import app.otto.model.EngineLayout
import app.otto.model.EngineMount
import app.otto.model.EnginePlan
import app.otto.model.Fuel
import app.otto.model.NumberedEngine

private fun six(turbo: Boolean) = NumberedEngine(EnginePlan(EngineLayout.Inline6, EngineMount.Lengthwise, turbo), CylinderOrder.BankByBank)

internal val BMW_M52 = EngineFamily(name = "BMW M52 or S52", cars = E36_SIXES + E36_M3, engine = six(turbo = false))

internal val BMW_M52TU = EngineFamily(name = "BMW M52TU", cars = E46_M52TU, engine = six(turbo = false))

internal val BMW_M54 = EngineFamily(
    name = "BMW M54",
    cars = E46_M54 + listOf(
        CarMatch("BMW", setOf("Z3"), 2001..2002),
        CarMatch("BMW", setOf("Z4"), 2003..2005),
        CarMatch("BMW", setOf("X3"), 2004..2006),
        CarMatch("BMW", setOf("X5"), 2001..2006, liters = 3.0),
        CarMatch("BMW", E39_M54_MODELS, 2001..2005),
    ),
    engine = six(turbo = false),
)

internal val BMW_N52 = EngineFamily(name = "BMW N52", cars = N52_CARS, engine = six(turbo = false))

internal val BMW_N54_N55 = EngineFamily(
    name = "BMW N54 or N55",
    cars = listOf(
        CarMatch("BMW", setOf("335i", "335xi", "335i xDrive", "335is"), 2007..2015),
        CarMatch("BMW", setOf("435i", "435i xDrive"), 2014..2016),
        CarMatch("BMW", setOf("135i", "135is"), 2008..2013),
        CarMatch("BMW", setOf("535i", "535i xDrive"), 2008..2016),
        CarMatch("BMW", setOf("X5"), 2011..2018, liters = 3.0, fuel = Fuel.Gasoline),
        CarMatch("BMW", setOf("X6"), 2008..2019, liters = 3.0, fuel = Fuel.Gasoline),
    ),
    engine = six(turbo = true),
)

internal val BMW_B58 = EngineFamily(name = "BMW B58", cars = B58_CARS_AND_SUPRA, engine = six(turbo = true))
