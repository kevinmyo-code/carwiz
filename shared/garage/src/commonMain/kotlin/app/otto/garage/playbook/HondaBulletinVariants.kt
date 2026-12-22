package app.otto.garage.playbook

private val HONDA_1990S_BULLETINS = listOf(
    PlaybookVariant(
        listOf(civicCar(1996..2000, 1.6), hondaCar("Accord", 1998..2002, liters = 2.3)),
        codes("P1381"),
        "On 1996-2000 Civics and 1998-2002 four-cylinder Accords, Honda traced P1381 to electrical noise around the distributor. Test: take off " +
            "the distributor cap and check that the metal shield on the coil is there, then check the coil. If both are good, unplug the " +
            "alternator's four-pin plug for one short drive in daylight, close to home. The battery does not charge meanwhile, and no light warns " +
            "you, so plug it back in right after. If the code returns, suspect the distributor. If it stays away, have the alternator tested before you buy one.",
        Bulletin("Honda", null, 10018467),
    ),
    PlaybookVariant(
        listOf(civicCar(1996..2000, 1.6)),
        codes("P0301", "P0302", "P0303", "P0304", "P0420"),
        "On 1996-2000 Civic DX, LX, and EX models with the single cam D16 engine, Honda traced misfires, pinging, and P0420 to loose wire " +
            "terminals on the igniter inside the distributor. Test: take off the cap and check that each terminal grips. Fix: crimp the " +
            "terminals. Replace the catalytic converter only if P0420 is stored.",
        Bulletin("Honda", "05-027", 10017639),
    ),
    PlaybookVariant(
        listOf(civicCar(1996..2000, 1.6)),
        codes("P0107", "P0108"),
        "On 1996-2000 Civic DX and LX models, Honda found moisture can freeze inside the MAP sensor, which reads intake manifold pressure. The " +
            "engine then idles rough after a cold start. Fix: a new MAP sensor. On Japan-built Civics, Honda also replaces the intake manifold.",
        Bulletin("Honda", "04-004", 10008368),
    ),
    PlaybookVariant(
        listOf(civicCar(1997..1997, 1.6), delSol(1997..1997)),
        codes("P0301", "P0302", "P0303", "P0304"),
        "On 1997 Civics except the HX, and on 1997 del Sols, Honda found the engine computer can report a misfire that is not there on a cold " +
            "start. Test: the engine runs smoothly, and the freeze frame shows the car standing still at more than 1,100 rpm. Fix: an updated engine computer.",
        Bulletin("Honda", "99-011", null),
    ),
    PlaybookVariant(
        listOf(civicCar(1998..2000, 1.6), hondaCar("Accord", 1998..2002), hondaCar("CR-V", 1998..2001), hondaCar("S2000", 2000..2003)),
        codes("P1457"),
        "On late 1990s and early 2000s Hondas, Honda found the EVAP bypass solenoid valve can corrode, mostly where roads are salted, and " +
            "set P1457. Test: $EVAP_VALVE_CLICK Fix: replace it if it is silent. A badly rusted valve can also damage the engine computer.",
        Bulletin("Honda", "03-001", 10000993),
    ),
    PlaybookVariant(
        listOf(acuraCar("Integra", 1999..2001)),
        codes("P1457"),
        "On 1999-2001 Integras, Acura found the EVAP bypass solenoid valve can corrode, mostly where roads are salted, and set P1457. Test: " +
            "$EVAP_VALVE_CLICK Fix: replace it if it is silent.",
        Bulletin("Acura", "03-001", 10000991),
    ),
    PlaybookVariant(
        listOf(acuraCar("Integra", 2000..2001)),
        codes("P0132"),
        "On 2000-2001 Integras, Acura found moisture can corrode the front oxygen sensor's connector and the engine wire harness. Test: unplug " +
            "the sensor and look for green or white corrosion. Fix: a new sensor and harness, with the plug tied up out of the wet.",
        Bulletin("Acura", "01-025", null),
    ),
    PlaybookVariant(
        listOf(hondaCar("CR-V", 1999..2001)),
        codes("P0172", "P0301", "P0302", "P0303", "P0304"),
        "On 1999-2001 CR-Vs, Honda found the exhaust valves can sink into the cylinder head until they no longer close fully. The engine idles " +
            "rough or starts hard. Test: measure the exhaust valve clearance cold. From 0.09 to 0.16 millimeters, adjust it to 0.16 to 0.20. " +
            "Below 0.09, Honda may replace the cylinder head.",
        Bulletin("Honda", "03-038", 10008524),
    ),
    PlaybookVariant(
        listOf(civicCar(2001..2001, 1.7)),
        codes("P1705"),
        "On 2001 Civics, Honda found a power surge can damage the engine computer and set P1705, sometimes with a lever stuck in Park or an " +
            "unsteady idle. Ask a dealer whether the car had the product update, which replaced the computer.",
        Bulletin("Honda", "00-098", 10129307),
    ),
)

private val HONDA_2010S_BULLETINS = listOf(
    PlaybookVariant(
        listOf(hondaCar("Civic", 2012..2013)),
        codes("P0128"),
        "On 2012-2013 Civics, Honda found the small air valve in the thermostat, called the jiggle valve, can stick open and set P0128. Test: " +
            "watch whether the coolant warms up slowly. If it does, a new thermostat is the likely fix.",
        Bulletin("Honda", "13-044", 10086661),
    ),
    PlaybookVariant(
        listOf(hondaCar("Civic", 2012..2013, liters = 1.8)),
        codes("P0101"),
        "On 2012-2013 Civics with the 1.8 liter engine, Honda fixed P0101 with an engine software update. Check the air filter and intake " +
            "hose, then ask a dealer about the update before you buy an air flow sensor.",
        Bulletin("Honda", "14-031", 10129290),
    ),
    PlaybookVariant(
        listOf(hondaCar("Civic", 2013..2013), hondaCar("Accord", 2013..2013)),
        codes("P2176"),
        "On 2013 Civics and Accords, Honda fixed P2176 with an engine software update, not a new throttle body.",
        Bulletin("Honda", "13-042", 10115198),
    ),
    PlaybookVariant(
        listOf(hondaCar("Civic", 2016..2016)),
        codes("P0326"),
        "On 2016 Civics, Honda found the engine computer can misread a good knock sensor and set P0326. Fix: an engine software update.",
        Bulletin("Honda", "16-018", 10106674),
    ),
    PlaybookVariant(
        listOf(civicCar(2012..2012), hondaCar("Accord", 2012..2013), hondaCar("CR-V", 2012..2013)),
        codes("P0455", "P0456"),
        "On 2012-2013 Hondas, Honda found the fuel cap's gasket can grip too hard, so the cap feels jerky and does not seal. Test: turn the cap " +
            "and feel for sticking. Fix: a new cap.",
        Bulletin("Honda", "14-010", 10129552),
    ),
    PlaybookVariant(
        listOf(hondaCar("Accord", 2013..2016, liters = 2.4), hondaCar("CR-V", 2015..2016)),
        codes("P0335", "P0339"),
        "On 2013-2016 four-cylinder Accords and 2015-2016 CR-Vs, Honda found corrosion between the engine harness and the crank sensor's " +
            "connector. Test: unplug the crank sensor and look for corrosion on the pins. Fix: Honda replaces both the engine wire harness and " +
            "the crank sensor.",
        Bulletin("Honda", "16-011", 10087906),
    ),
    PlaybookVariant(
        listOf(hondaCar("Accord", 2013..2015)),
        codes("P2422"),
        "On 2013-2015 Accords, Honda found dirt can clog the vent tube of the fuel vapor canister and set P2422. Test: take the vent tube off, " +
            "tap it, and look for dirt. Fix: if it is dirty, Honda replaces the canister and fits a new vent tube.",
        Bulletin("Honda", "15-010", 10099929),
    ),
    PlaybookVariant(
        listOf(hondaCar("Accord", 2006..2007, liters = 2.4), hondaCar("CR-V", 2005..2006), hondaCar("Element", 2007..2008), hondaCar("S2000", 2006..2008)),
        codes("P2271"),
        "On mid 2000s four-cylinder Hondas, Honda found P2271 names the rear oxygen sensor, but the cause is usually the front air-fuel " +
            "sensor's signal. Honda's fix is to replace both sensors.",
        Bulletin("Honda", null, 10142447),
    ),
    PlaybookVariant(
        listOf(acuraCar("TSX", 2007..2008)),
        codes("P2271"),
        "On 2007-2008 TSXs, Acura found P2271 names the rear oxygen sensor, but the cause is usually the front air-fuel sensor's signal. Acura's " +
            "fix is to replace both sensors.",
        Bulletin("Acura", null, 10142451),
    ),
    PlaybookVariant(
        listOf(hondaCar("Accord", 2006..2007), civicCar(2006..2007)),
        codes("P0111", "P0128", "P2183", "P2185"),
        "On 2006-2007 Accords and Civics, Honda told its dealers to check the second coolant temperature sensor for these codes. Test: with the " +
            "car cold after a night parked, a shop scan tool should show both coolant sensors close to the air temperature.",
        Bulletin("Honda", null, 10024896),
    ),
)

internal val HONDA_BULLETIN_VARIANTS = HONDA_K_SERIES_BULLETINS + HONDA_1990S_BULLETINS + HONDA_CLASSIC_BULLETINS + HONDA_2010S_BULLETINS
