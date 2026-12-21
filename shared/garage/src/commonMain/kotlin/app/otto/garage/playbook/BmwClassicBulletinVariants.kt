package app.otto.garage.playbook

internal val BMW_CLASSIC_BULLETIN_VARIANTS = listOf(
    PlaybookVariant(
        listOf(
            CarMatch("BMW", setOf("325i", "325xi", "325Ci", "330i", "330xi", "330Ci"), 2001..2005),
            CarMatch("BMW", setOf("Z4"), 2003..2005),
        ),
        codes("P0171", "P0174"),
        "On BMW sixes with the M54 or M56 engine, BMW lists three possible causes for a mixture that is too lean: the wrong air " +
            "filter, air that gets in past the airflow sensor, or a bad airflow sensor. A BMW scanner shows these faults as 2882 " +
            "and 2883. Check the air filter first, since it is the quickest.",
        Bulletin("BMW", null, 10032812),
    ),
    PlaybookVariant(
        E46_M52TU,
        codes("P0171", "P0174"),
        "BMW ran a voluntary emissions recall, number 02E-A01, on some 1999 and 2000 cars because the crankcase vent hose fails " +
            "early. A split vent hose lets in extra air and makes the engine run lean. Ask a BMW dealer whether this car was " +
            "included, and check that hose before other parts.",
        Bulletin("BMW", null, 633492),
    ),
    PlaybookVariant(
        listOf(CarMatch("BMW", setOf("323i", "328i"), 1999..1999)),
        codes("P0411", "P0491", "P0492", "P1421", "P1422", "P1423", "P1432"),
        "In September 1998, BMW told its dealers that on the then new E46, the vacuum hose to the secondary air check valve may " +
            "be routed wrong. Test: with the engine off and cool, follow that thin hose from the check valve and look for a kink, " +
            "a pinch, a crack, or damage where it touches other parts, before you replace the pump.",
        Bulletin("BMW", "SI B12 04 98", 602474),
    ),
    PlaybookVariant(
        listOf(CarMatch("BMW", setOf("325i", "325xi", "325Ci", "330i", "330xi", "330Ci"), 2001..2001)),
        codes("P1444", "P1445", "P1446", "P1447", "P1448", "P1449", "P1473"),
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
        listOf(CarMatch("BMW", setOf("M3", "M3Ci"), 2001..2003)),
        codes("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306"),
        "On the E46 M3 built from March 2001 to November 2002, BMW found that the insulation inside Bremi ignition coils breaks " +
            "down, which weakens the spark and causes misfires. Test: look at the coils. Bremi coils have a shiny all-black " +
            "housing, and the last four digits on it are the week and year they were made. If one Bremi coil fails and the others " +
            "are dated week 42 of 2002 or earlier, BMW says to replace all six. Bosch coils, with a silver housing, are not part of this.",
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
        Bulletin("BMW", null, 619677),
    ),
    PlaybookVariant(
        M44_FOURS,
        codes("P0505", "P0506", "P0507"),
        "On cars with the 1.9 liter M44 four, BMW told its dealers that the idle control valve can bind and make a whistling " +
            "noise. If you hear a whistle from the intake at idle, check that valve first.",
        Bulletin("BMW", null, 600536),
    ),
)
