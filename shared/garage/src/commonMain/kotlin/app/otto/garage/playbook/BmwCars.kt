package app.otto.garage.playbook

import app.otto.model.Fuel

internal val E46_SIXES = listOf(
    CarMatch("BMW", setOf("323i", "323Ci", "325i", "325Ci", "325xi", "328i", "328Ci", "330i", "330Ci", "330xi"), 1999..2006),
    CarMatch("BMW", setOf("3 Series"), 2000..2005),
)

internal val E9X_328 = setOf("328i", "328xi", "328i xDrive")

internal val N52_1_AND_3_SERIES = listOf(
    CarMatch("BMW", setOf("128i"), 2008..2013),
    CarMatch("BMW", setOf("325i", "325xi", "330i", "330xi"), 2006..2006),
    CarMatch("BMW", E9X_328, 2007..2011),
    CarMatch("BMW", E9X_328, 2012..2013, liters = 3.0),
)

internal val N52_CARS = N52_1_AND_3_SERIES + listOf(
    CarMatch("BMW", setOf("525i", "525xi", "530i", "530xi"), 2006..2007),
    CarMatch("BMW", setOf("528i", "528xi", "528i xDrive"), 2008..2011),
    CarMatch("BMW", setOf("X3"), 2007..2010, liters = 3.0),
    CarMatch("BMW", setOf("X5"), 2007..2010, liters = 3.0, fuel = Fuel.Gasoline),
    CarMatch("BMW", setOf("Z4"), 2006..2008, liters = 3.0),
)
