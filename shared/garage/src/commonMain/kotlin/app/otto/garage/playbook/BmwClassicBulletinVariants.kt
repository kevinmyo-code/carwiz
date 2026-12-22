package app.otto.garage.playbook

private val MISFIRES = codes("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306")

private val MISFIRES_OF_A_V8_OR_V12 = codes("P0307", "P0308", "P0309", "P0310", "P0311", "P0312")

private val E46_M54_MODELS = setOf("325i", "325xi", "325Ci", "330i", "330xi", "330Ci")

internal val BMW_CLASSIC_BULLETIN_VARIANTS = listOf(
    PlaybookVariant(
        E46_M54 + CarMatch("BMW", setOf("Z4"), 2003..2005),
        codes("P0171", "P0174"),
        "On BMW sixes with the M54 or M56 engine, BMW lists three possible causes for a mixture that is too lean: the wrong air " +
            "filter, air that gets in past the airflow sensor, or a bad airflow sensor. A BMW scanner shows these faults as 2882 " +
            "and 2883. Check the air filter first, since it is the quickest. BMW allows only its own filter element on these cars, " +
            "part 13 72 1 744 869.",
        Bulletin("BMW", "SI B12 20 07", 10032812),
    ),
    PlaybookVariant(
        M52TU_CARS,
        codes("P0170", "P0171", "P0173", "P0174", "P1188", "P1189") + MISFIRES,
        "On 1999 and 2000 sixes built from November 1998 to February 2000, BMW ran a free emissions recall, number 02E-A01, " +
            "because the crankcase vent hose breaks down from the inside and gets a hole. The extra air makes the engine run rough " +
            "and can set mixture and misfire codes. The hose sits under the plastic cover over the fuel injectors. Ask a BMW dealer " +
            "whether this car had the recall, and check that hose before other parts.",
        Bulletin("BMW", "SI 11 09 01", 633492),
    ),
    PlaybookVariant(
        M52TU_CARS,
        codes("P0125", "P0128"),
        "On 1999 and 2000 sixes built from June 1998 to March 2000, BMW ran a free emissions recall, number 01E-A02, because lugs " +
            "inside the thermostat can break. Then the temperature gauge swings in and out of the red, and the heater is weak. If " +
            "the gauge goes into the red, stop and switch the engine off. An original thermostat with the name Behr on its housing " +
            "has to be replaced, and you can read the name without taking the thermostat off. Ask a BMW dealer whether this car had " +
            "the recall.",
        Bulletin("BMW", "SI 11 07 01", null),
    ),
    PlaybookVariant(
        M52_AND_S52_CARS,
        codes("P0335", "P1396"),
        "On sixes built from June 1995 to January 1999, BMW ran a free emissions recall, number 99E-A01, because the crankshaft " +
            "position sensor fails inside. Look at the sensor, which is below the starter. If its plug is on the sensor itself, the " +
            "improved sensor is already there. If not, do not buy a sensor alone, because the improved one runs on 12 volts and " +
            "needs BMW's adapter harness. Ask a BMW dealer whether this car had the recall.",
        Bulletin("BMW", "SI 12 10 99", null),
    ),
    PlaybookVariant(
        listOf(E36_328_UNTIL_1998, E39_528_WITH_M52) + E36_M3.madeIn(1996..1998),
        codes("P0133", "P0153"),
        "On the 328i, 528i, and M3 built from October 1995 to November 1997, BMW ran a free emissions recall, number 98E-A01. Deposits " +
            "slow the front oxygen sensors down, and the engine computer's first software could not allow for that. BMW's repair is new " +
            "software, and BMW says that this code is then no reason to replace a sensor. Ask a BMW dealer whether this car had the " +
            "recall before you buy one. If it did, the sensor may simply be worn out.",
        Bulletin("BMW", "SI 12 10 97", null),
    ),
    PlaybookVariant(
        E36_SIXES.madeIn(1996..1998) + E39_528_WITH_M52 + z3(1997..1998, 2.8),
        codes("P1519"),
        "On sixes with the M52 engine built before June 1998, BMW found that the small control piston in the VANOS unit can have a " +
            "burr and jam, and the engine may then idle roughly. Test: with the engine off and cool, look for damaged wires at the " +
            "VANOS solenoid. Take the solenoid out, and push the spring-loaded piston behind it with a finger. It has to move freely. " +
            "If it binds, fit the improved piston, BMW part 11 36 1 738 495, with a little clean engine oil. BMW says to replace the " +
            "whole VANOS unit only if the new piston jams too. Tighten the solenoid to 30 newton meters.",
        Bulletin("BMW", "SI 11 09 98", null),
    ),
    PlaybookVariant(
        listOf(CarMatch("BMW", E46_M54_MODELS + setOf("525i", "530i"), 2001..2001), CarMatch("BMW", setOf("X5"), 2001..2001, liters = 3.0)) +
            z3(2001..2001, 2.5, 3.0),
        codes("P0335", "P0339", "P1396"),
        "On 2001 sixes built up to January 2001, BMW found two causes for this fault: a crankshaft sensor that fails inside, and a " +
            "mistake in the engine computer's software. BMW's repair is a new sensor and a software update. If a new sensor did " +
            "not cure it, ask a BMW shop whether the computer has that update.",
        Bulletin("BMW", "SI B12 07 02", null),
    ),
    PlaybookVariant(
        listOf(CarMatch("BMW", setOf("323i", "328i"), 1999..1999)),
        codes("P0411", "P0491", "P0492", "P1421", "P1423", "P1432"),
        "On the first E46 cars, built from April to July 1998, BMW found that the thin vacuum hose to the secondary air check " +
            "valve may be routed wrong, so that it touches the exhaust or the oxygen sensor. Test: with the engine off and cool, " +
            "follow that hose from the check valve. It belongs under the oxygen sensor wiring, held in its clip. If it is burned, " +
            "cracked, or pinched, fix the hose before you replace the pump.",
        Bulletin("BMW", "SI 12 04 98", 602474),
    ),
    PlaybookVariant(
        listOf(CarMatch("BMW", E46_M54_MODELS, 2001..2001)),
        codes("P1444", "P1447", "P1448", "P1449"),
        "On some E46 cars with the M54 engine built from January to August 2000, BMW found that the fuel tank leak check pump " +
            "can set its own fault when nothing leaks. A BMW scanner shows it as fault 142. If the car was built in those months, " +
            "suspect the pump before you look for a leak.",
        Bulletin("BMW", "SI B16 03 00", 616140),
    ),
    PlaybookVariant(
        listOf(CarMatch("BMW", setOf("325Ci"), 2005..2006)),
        codes("P0411", "P0491"),
        "This applies only to the SULEV version of the 325Ci, with the M56 engine, built from June 2005 to May 2006. BMW found " +
            "that parts of its secondary air system deteriorate and turn on the check engine light, with BMW fault 2761. " +
            "Emissions recall 07E-A03 replaces the check valve, a vacuum line, and a vacuum hose. Ask a BMW dealer to check the " +
            "VIN before you pay for parts.",
        Bulletin("BMW", "SI B12 13 07", 10024511),
    ),
    PlaybookVariant(
        listOf(CarMatch("BMW", E46_M54_MODELS, 2003..2005), CarMatch("BMW", setOf("525i", "525iA", "530i", "530iA"), 2003..2003)) +
            listOf(CarMatch("BMW", setOf("X5"), 2003..2005, liters = 3.0), CarMatch("BMW", setOf("X3"), 2004..2005)) +
            listOf(CarMatch("BMW", setOf("Z4"), 2003..2005), CarMatch("BMW", setOf("745i", "745Li"), 2002..2005)) +
            CarMatch("BMW", setOf("760Li"), 2003..2005),
        MISFIRES + MISFIRES_OF_A_V8_OR_V12,
        "BMW ran a free emissions recall, number 05E-A01, because the insulation inside Bremi ignition coils fails and weakens the " +
            "spark. It covers sixes built from September 2002 to November 2004, and the 745 and 760 built up to November 2004. " +
            "Test: with the ignition off, look at the coils. Bremi coils have a shiny all-black housing and the name BREMI on the " +
            "rubber cover. Bosch coils, with a silver housing, are fine. Ask a BMW dealer whether this car had the recall. If you " +
            "buy coils yourself, replace every Bremi coil, not just the one that fails.",
        Bulletin("BMW", "SI B12 13 05", null),
    ),
    PlaybookVariant(
        listOf(CarMatch("BMW", setOf("M3", "M3Ci"), 2001..2003)) + z3(2001..2002, 3.15, 3.2),
        MISFIRES,
        "On the E46 M3 built from March 2001 to November 2002 or from January to July 2003, and on the M roadster and coupe built " +
            "from February 2001 to June 2002, BMW found that the insulation inside Bremi ignition coils breaks down, which weakens " +
            "the spark and causes misfires. Test: look at the coils. Bremi coils have a shiny all-black housing, and the last four " +
            "digits on it are the week and year they were made. If one Bremi coil fails and the others are dated week 42 of 2002 or " +
            "earlier, or week 1 to week 24 of 2003, BMW says to replace all six. The improved coil is BMW part 12 13 7 551 260. Bosch " +
            "coils, with a silver housing, are not part of this.",
        Bulletin("BMW", "SI B12 08 03", 10002150),
    ),
    PlaybookVariant(
        E46_M3,
        codes("P0420", "P0430"),
        "On the E46 M3 built from May 2001 to August 2006, BMW found that the engine computer's original software can judge the " +
            "catalytic converters wrongly and set a converter code when they are fine. Emissions recall 08E-A03 reprograms the " +
            "computer. Before you buy a converter, ask a BMW dealer whether this car had that recall.",
        Bulletin("BMW", "SI B12 22 08", 10032574),
    ),
    PlaybookVariant(
        listOf(
            CarMatch("BMW", setOf("318i", "318iS", "318iC", "318ti"), 1997..1997),
            CarMatch("BMW", setOf("Z3"), 1997..1997, liters = 1.9),
        ),
        codes("P0420"),
        "On 1997 cars with the 1.9 liter engine built from January to August 1997, BMW found that the catalytic converter can " +
            "rattle, turn on the check engine light, and hurt how the car drives. BMW ran an emissions recall to replace it. " +
            "Listen for a rattle from under the car, and ask a BMW dealer whether this car's converter was already replaced.",
        Bulletin("BMW", "SI 18 01 00", 619677),
    ),
    PlaybookVariant(
        M44_FOURS.madeIn(1996..1997),
        codes("P0505", "P0506", "P0507"),
        "On cars with the 1.9 liter M44 four built before January 1997, BMW found that the idle control valve can bind shut. Then the " +
            "engine may not start, or may start only with the gas pedal pressed. The valve can also whistle at idle. The improved " +
            "valve is BMW part 13 41 1 435 846. Tighten its bolts to only 7 Nm, because more can damage the valve.",
        Bulletin("BMW", "SI 13 04 97", 600536),
    ),
    PlaybookVariant(
        listOf(CarMatch("BMW", setOf("325i", "330i"), 2001..2003), CarMatch("BMW", setOf("325xi", "330xi"), 2002..2005)) +
            CarMatch("BMW", setOf("X5"), 2001..2006, liters = 3.0),
        codes("P0505", "P0506"),
        "If the idle dips only in slow turns or while parking, BMW says that the engine computer's software is the cause, and a " +
            "software update cures it. Ask a BMW shop about this bulletin before you buy an idle valve or other parts.",
        Bulletin("BMW", "SI B12 57 06", null),
    ),
)
