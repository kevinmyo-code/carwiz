package app.otto.garage.playbook

private val M54_CARS_UNTIL_2003 = E46_M54.madeIn(2001..2003) + CarMatch("BMW", E39_M54_MODELS, 2001..2003) +
    CarMatch("BMW", setOf("X5"), 2001..2003, liters = 3.0) + z3(2001..2002, 2.5, 3.0)

private val E46_WITH_THE_ZF_AUTOMATIC = listOf(
    CarMatch("BMW", setOf("323i"), 1999..2000),
    CarMatch("BMW", setOf("325Ci", "330Ci"), 2001..2006),
    CarMatch("BMW", setOf("325i", "330i"), 2001..2005),
)

private const val OXYGEN_SENSOR_SOFTWARE =
    "BMW found that the engine computer's software can set oxygen sensor codes when the sensors are fine. New software cures it, and " +
        "BMW says that the sensors then need no replacement. Ask a BMW shop whether the computer has that update before you buy a " +
        "sensor. If it does, test the sensor and its wiring as usual."

internal val BMW_E46_BULLETIN_VARIANTS = listOf(
    PlaybookVariant(
        M54_CARS_UNTIL_2003,
        codes(
            "P0131", "P0132", "P0134", "P0135", "P0137", "P0138", "P0140", "P0141",
            "P0151", "P0152", "P0154", "P0155", "P0157", "P0158", "P0160", "P0161",
        ),
        "On sixes with the M54 engine built from September 2000 to September 2003, or to June 2003 on the 5 Series, $OXYGEN_SENSOR_SOFTWARE " +
            "A rear-wheel drive 3 Series built from March 2003 has a newer engine computer that the bulletin does not cover.",
        Bulletin("BMW", "SI B12 07 04", null),
    ),
    PlaybookVariant(
        E46_M3.madeIn(2001..2003) + z3(2001..2002, 3.15, 3.2),
        codes("P0131", "P0132", "P0134", "P0151", "P0152", "P0154"),
        "On the M3 built from February 2001 to September 2003, and on the M roadster and coupe with the same engine, $OXYGEN_SENSOR_SOFTWARE",
        Bulletin("BMW", "SI B12 07 04", null),
    ),
    PlaybookVariant(
        M54_CARS_UNTIL_2003,
        codes("P0121", "P0122", "P0123", "P0221", "P0222", "P0223", "P1632", "P1633", "P1634", "P1635", "P1638", "P1639"),
        "On sixes with the M54 engine built up to June 2003, BMW found that the electronic throttle's motor can fail inside, and that " +
            "the pins in its plug get dirty or loose. The engine may drop into a low power mode, and the fault may come and go. " +
            "Test: with the ignition off, take off the air filter box and the intake boot, and read the date on the throttle's " +
            "black plastic housing. BMW replaces a throttle dated before 01-05-02, which is May 1, 2002, and keeps a later one. It " +
            "replaces the engine wiring harness either way, so check the pins of the throttle plug before you buy a throttle.",
        Bulletin("BMW", "SI B12 10 02", null),
    ),
    PlaybookVariant(
        E46_M54.madeIn(2001..2003) + CarMatch("BMW", E39_M54_MODELS, 2001..2003),
        codes("P0125"),
        "On sixes with the M54 engine built up to January 2003, BMW found that the temperature gauge can go to red in a long warm-up " +
            "below about 14 degrees Fahrenheit with the heater on full, though the engine is not hot. The software is the cause, " +
            "and BMW says to update it and not to replace the thermostat. Treat a red gauge as real first: stop, switch the engine " +
            "off, and check the coolant level once it is cold.",
        Bulletin("BMW", "SI B11 11 06", null),
    ),
    PlaybookVariant(
        listOf(
            CarMatch("BMW", setOf("325i", "330i", "325Ci", "330Ci"), 2002..2003),
            CarMatch("BMW", setOf("325xi", "330xi"), 2002..2005),
            CarMatch("BMW", setOf("X5"), 2004..2006, liters = 3.0),
        ),
        codes("P0117"),
        "On sixes with the M54 engine, BMW found that the temperature gauge can jump to red for a few seconds, drop back to normal, " +
            "and set this code, though the engine is not hot. The software is the cause. It covers rear-wheel drive E46 cars built " +
            "from September 2001 to March 2003, all-wheel drive ones to December 2005, and the X5 3.0 from June 2003. Treat a red " +
            "gauge as real first: stop, switch the engine off, and check the coolant level once it is cold. Then look at the freeze " +
            "frame. If it shows 1,551 to 2,999 rpm, or a coolant temperature of 30 to 120 degrees Celsius, BMW updates the software. " +
            "BMW also accepts an air mass of 130 to 319 milligrams per stroke, which its own scanner shows. If none of these fits, " +
            "test the coolant temperature sensor and its wiring.",
        Bulletin("BMW", "SI B12 45 06", null),
    ),
    PlaybookVariant(
        E46_M3,
        codes("P0171", "P0172", "P0174", "P0175"),
        "On the E46 M3, BMW ties fuel mixture faults to a disturbed intake. The idle may be rough or sit near 900 rpm, and the engine " +
            "may hesitate. The usual causes are a missing air diffuser in the lid of the air filter box, an aftermarket filter or cold " +
            "air kit, or a cracked or loose duct. Test: with the engine off, lift the lid of the filter box and see that the diffuser " +
            "is there. Follow the ducts, from the front bumper to the engine. The diffuser comes only with a whole new lid.",
        Bulletin("BMW", "SI B12 12 07", null),
    ),
    PlaybookVariant(
        E46_M3.madeIn(2001..2001) + z3(2001..2001, 3.15, 3.2),
        codes("P0102", "P0103", "P0171", "P0174"),
        "On the 2001 M3 and the 2001 M roadster and coupe, BMW found that the airflow sensor can fail early and give wrong readings. " +
            "That can also set mixture codes. The improved sensor is BMW part 13 62 7 830 359. BMW's longer warranty on it has run out. " +
            "Check the intake for leaks and for a missing air diffuser before you buy one.",
        Bulletin("BMW", "SI B12 23 05", null),
    ),
    PlaybookVariant(
        E46_WITH_THE_ZF_AUTOMATIC + CarMatch("BMW", E39_M54_MODELS, 2001..2003) + CarMatch("BMW", setOf("Z4"), 2003..2005),
        codes("P0741"),
        "This applies only to an automatic with the ZF 5HP19 transmission. BMW found that a small seal inside the torque converter, on " +
            "the turbine shaft, can break down and let the lock-up clutch slip. A shop has to take the converter out and look at the " +
            "seal, and replaces the converter if the seal is damaged. If the fluid is dirty, BMW changes the fluid and the strainer " +
            "too. Ask the shop which transmission the car has before you agree to a converter.",
        Bulletin("BMW", "SI B24 03 06", null),
    ),
)
