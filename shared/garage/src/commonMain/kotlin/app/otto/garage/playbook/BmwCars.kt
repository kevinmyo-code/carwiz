package app.otto.garage.playbook

import app.otto.model.Fuel

internal val E36_328_UNTIL_1998 = CarMatch("BMW", setOf("328i", "328iS", "328iC"), 1996..1998)

internal val E39_528_WITH_M52 = CarMatch("BMW", setOf("528i"), 1997..1998)

internal val E36_SIXES = listOf(
    E36_328_UNTIL_1998,
    CarMatch("BMW", setOf("323iS", "323iC"), 1998..1999),
    CarMatch("BMW", setOf("328iS", "328iC"), 1999..1999),
)

internal val E36_M3 = listOf(CarMatch("BMW", setOf("M3"), 1996..1999))

private val E36_318_WITH_M44 = CarMatch("BMW", setOf("318i", "318iS", "318iC"), 1996..1998)

private val E36_BEFORE_OBD2_EXCEPT_THE_318TI = listOf(
    CarMatch("BMW", setOf("318i", "325i", "325iS"), 1992..1995),
    CarMatch("BMW", setOf("318iS"), 1993..1995),
    CarMatch("BMW", setOf("325iC"), 1994..1995),
    CarMatch("BMW", setOf("318iC", "M3"), 1995..1995),
)

internal val E36_BEFORE_OBD2 = E36_BEFORE_OBD2_EXCEPT_THE_318TI + CarMatch("BMW", setOf("318ti"), 1995..1995)

internal val E36_EXCEPT_THE_318TI = E36_BEFORE_OBD2_EXCEPT_THE_318TI + E36_SIXES + E36_M3 + E36_318_WITH_M44

internal val M44_FOURS = listOf(
    E36_318_WITH_M44,
    CarMatch("BMW", setOf("318ti"), 1996..1999),
    CarMatch("BMW", setOf("Z3"), 1996..1998, liters = 1.9),
)

private val NHTSA_NAME_OF_A_2000_323CI = CarMatch("BMW", setOf("325Ci"), 2000..2000)

internal val E46_M52TU = listOf(CarMatch("BMW", setOf("323i", "323Ci", "328i", "328Ci"), 1999..2000), NHTSA_NAME_OF_A_2000_323CI)

internal val E46_M54 = listOf(
    CarMatch("BMW", setOf("325i", "325xi", "330i", "330xi"), 2001..2005),
    CarMatch("BMW", setOf("325Ci", "330Ci"), 2001..2006),
)

internal val E46_SIXES = E46_M52TU + E46_M54 + CarMatch("BMW", setOf("3 Series"), 2000..2005)

internal val E39_M54_MODELS = setOf("525i", "525iA", "530i", "530iA")

internal val E46_M3 = listOf(CarMatch("BMW", setOf("M3", "M3Ci"), 2001..2006))

internal fun z3(years: IntRange, vararg liters: Double) = liters.map { CarMatch("BMW", setOf("Z3"), years, liters = it) }

internal val M52_AND_S52_CARS = E36_SIXES + E36_M3 + E39_528_WITH_M52 + z3(1997..1998, 2.8) + z3(1998..1999, 3.15, 3.2)

internal val M52TU_CARS = E46_M52TU + CarMatch("BMW", setOf("528i"), 1999..2000) + z3(1999..2000, 2.5, 2.8)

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
