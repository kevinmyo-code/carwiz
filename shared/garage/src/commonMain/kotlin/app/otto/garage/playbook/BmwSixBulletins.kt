package app.otto.garage.playbook

import app.otto.model.Fuel

internal val VANOS_GEAR_BOLTS = BmwBulletin(
    number = "SI B12 14 12",
    nhtsaId = 10149287,
    cars = listOf(
        CarMatch("BMW", setOf("128i"), 2010..2012),
        CarMatch("BMW", setOf("135i"), 2011..2012),
        CarMatch("BMW", E9X_328, 2010..2012, liters = 3.0),
        CarMatch("BMW", setOf("335i", "335xi", "335i xDrive"), 2011..2012),
        CarMatch("BMW", setOf("528i", "528xi", "528i xDrive"), 2010..2011),
        CarMatch("BMW", setOf("535i", "535i xDrive"), 2010..2012),
        CarMatch("BMW", setOf("640i"), 2012..2012),
        CarMatch("BMW", setOf("X3"), 2010..2011, liters = 3.0),
        CarMatch("BMW", setOf("X5"), 2010..2012, liters = 3.0, fuel = Fuel.Gasoline),
        CarMatch("BMW", setOf("X6"), 2011..2012, liters = 3.0),
        CarMatch("BMW", setOf("Z4"), 2010..2011, liters = 3.0),
    ),
    codes = bmwCodes(
        "2A7A", "2A7C", "2A82", "2A87", "2D54", "2D55", "2D5A", "2D5B", "2D60", "2D61", "2D9F", "2DA1", "300C", "300D", "300E", "300F",
        "130104", "130108", "130304", "130308", "130E11", "130F11", "164020", "164021", "164030", "164031",
    ),
    finding = "the bolts on a VANOS gear can loosen or break on N51, N52, and N55 sixes built from September 2009 to as late as " +
        "April 2012, with a rattle, lost power, and the check engine light. Because the engine can stall, BMW later recalled " +
        "cars built up to July 2012, and a dealer fits new bolts free under NHTSA recall 14V-176 or 23V-707",
)

internal val VANOS_SOLENOIDS = BmwBulletin(
    number = "SI B11 02 08",
    nhtsaId = 10181214,
    cars = N52_CARS.madeIn(2006..2010) + listOf(
        CarMatch("BMW", setOf("135i"), 2008..2010),
        CarMatch("BMW", setOf("335i", "335xi", "335i xDrive"), 2007..2010),
        CarMatch("BMW", setOf("535i", "535xi", "535i xDrive"), 2008..2010),
        CarMatch("BMW", setOf("X6"), 2008..2010, liters = 3.0),
    ),
    codes = bmwCodes("2A82", "2A87", "130108", "130308"),
    finding = "on N51, N52, and N54 sixes built from March 2005 to January 2010, too little oil pressure can reach the intake VANOS " +
        "unit, and engine power drops, usually until the ignition is cycled. BMW first checks that the insert in the oil filter " +
        "cap is there, then replaces both VANOS solenoids and changes the oil",
)

private val ECCENTRIC_SHAFT_SENSOR_OIL = BmwBulletin(
    number = "SI B11 06 16",
    nhtsaId = 10151300,
    cars = N52_CARS + listOf(
        CarMatch("BMW", setOf("X3"), 2011..2012, liters = 3.0),
        CarMatch("BMW", setOf("Z4"), 2009..2011, liters = 3.0),
    ),
    codes = bmwCodes("2A37", "2A47", "134E08"),
    finding = "on N51 and N52 sixes, oil can leak past the Valvetronic sensor gasket into the sensor plug or the engine computer's " +
        "plug, with rough running, a crank but no start, or the check engine light",
)

private val LEAK_PUMP = BmwBulletin(
    number = "SI B01 05 11",
    nhtsaId = 10151160,
    cars = listOf(CarMatch("BMW", setOf("X5"), 2007..2009, liters = 3.0, fuel = Fuel.Gasoline)),
    codes = bmwCodes("2A17", "2B3A", "2B3B", "2B3C", "2B3D"),
    finding = "the fuel tank leak check pump (DMTL) can fail on 2007 to 2009 X5 3.0si and xDrive30i cars, and BMW extended its " +
        "warranty to 10 years or 120,000 miles, which has run out by now",
)

internal val BMW_SIX_BULLETINS = listOf(VANOS_GEAR_BOLTS, VANOS_SOLENOIDS, ECCENTRIC_SHAFT_SENSOR_OIL, LEAK_PUMP)
