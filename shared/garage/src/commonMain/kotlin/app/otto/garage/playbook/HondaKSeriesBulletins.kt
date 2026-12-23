package app.otto.garage.playbook

private val EARLY_K24_CARS =
    listOf(hondaCar("CR-V", 2002..2009), hondaCar("Element", 2003..2011), hondaCar("Accord", 2003..2012, liters = 2.4), civicCar(2002..2005, 2.0))

internal val HONDA_K_SERIES_BULLETINS = listOf(
    PlaybookVariant(
        turboCivicTypeR(2023..2024),
        codes("P0011"),
        "On 2023-2024 Civic Type Rs, Honda found the intake cam timing can miss its target during warm-up and set P0011. Test: check the " +
            "oil level first. Fix: a dealer updates the engine software and reruns the cam timing learn. No parts are needed if that clears it.",
        Bulletin("Honda", "24-070", 10253840),
    ),
    PlaybookVariant(
        listOf(CarMatch("Acura", setOf("Integra Type S"), 2024..2024), CarMatch("Acura", setOf("Integra"), 2024..2024, liters = 2.0)),
        codes("P0011"),
        "On the 2024 Integra Type S, Acura found the engine software can let the intake cam timing overshoot and set P0011. Test: check the " +
            "oil level first. Fix: a dealer updates the software and reruns the cam timing learn.",
        Bulletin("Acura", "24-026", 10253575),
    ),
    PlaybookVariant(
        turboCivicTypeR(2023..2025),
        codes("P0369"),
        "On 2023-2025 Civic Type Rs, Honda found the engine software can mistake the exhaust cam timing motor for sensor noise at startup " +
            "and set P0369. Fix: a dealer software update, not a new cam sensor.",
        Bulletin("Honda", "25-023", 11015700),
    ),
    PlaybookVariant(
        turboCivicTypeR(2017..2021),
        codes("P0304"),
        "On 2017-2021 Civic Type Rs, Honda found water can enter the hood scoop and pool in the number 4 spark plug hole, where it corrodes " +
            "the coil, tube, and plug. Test: pull the number 4 coil and look for water or rust. Fix: a redesigned cylinder head cover, a " +
            "spark plug, and a coil. If rust has eaten into the plug tube, Honda replaces the whole cylinder head, so get it checked soon.",
        Bulletin("Honda", "25-062", 11024893),
    ),
    PlaybookVariant(
        turboCivicTypeR(2017..2017),
        codes("P0035"),
        "On 2017 Civic Type Rs, Honda found a wire to the turbo bypass solenoid can shake until it breaks, which sets P0035 with a rev match " +
            "warning. Fix: an updated engine wire harness. Ask a dealer whether the car had this product update.",
        Bulletin("Honda", "18-044", 10182986),
    ),
    PlaybookVariant(
        turboCivicTypeR(2018..2020),
        codes("P0087"),
        "Honda has a safety recall on 2018-2020 Civic Type Rs, number 23V-858, because the wheel inside the fuel pump can swell and seize. The " +
            "engine may set P0087, fail to start, or stall while driving. Test: ask a dealer to check the VIN before any other repair, even if the " +
            "pump was replaced before. Fix: a new fuel pump motor, for free.",
        Bulletin("Honda", "24-029", null),
    ),
    PlaybookVariant(
        listOf(civicCar(2006..2008, 2.0)),
        codes("P1116"),
        "On 2006-2007 Civic Sis and some 2008s, Honda found the engine computer can misread a good coolant temperature sensor and set P1116. " +
            "Test: compare the coolant temperature with the air temperature after a night parked. Fix: an engine software update.",
        Bulletin("Honda", "08-035", null),
    ),
    PlaybookVariant(
        listOf(civicCar(2006..2006, 2.0)),
        codes("P0420"),
        "On 2006 Civic Sis, Honda found the engine software can misjudge a good catalytic converter and set P0420. Ask a dealer whether the " +
            "car has the update before you buy a converter.",
        Bulletin("Honda", "08-015", null),
    ),
    PlaybookVariant(
        listOf(civicCar(2006..2008, 2.0)),
        codes("P0134", "P0135", "P0171", "P1157"),
        "On 2006-2008 Civic Sis, Honda found grease from an under-hood fuse box connector can melt, run down the wiring, and drip into the " +
            "front air-fuel sensor's connector. Test: unplug that four-pin connector and look for grease. Fix: a new sensor and a short " +
            "extra harness that keeps the grease out.",
        Bulletin("Honda", "10-062", null),
    ),
    PlaybookVariant(
        listOf(civicCar(2006..2011)),
        codes("P2422"),
        "On 2006-2011 Civics, Honda found spider webs can block the vent tube of the fuel vapor canister and set P2422. Test: pull the vent " +
            "tube and look through it. Fix: replace the tube. It runs beside the fuel tank, so a shop does this on a lift.",
        Bulletin("Honda", "11-036", null),
    ),
    PlaybookVariant(
        listOf(acuraCar("RSX", 2002..2006)),
        codes("P2646", "P2647"),
        "On 2002-2006 RSXs, Acura traced P2646 and P2647 to the VTEC oil pressure switch, called the rocker arm oil pressure switch. Test: " +
            "check the oil level first. Fix: a new switch and O-ring, tightened to 22 newton meters.",
        Bulletin("Acura", "13-009", null),
    ),
    PlaybookVariant(
        EARLY_K24_CARS,
        codes("P2646", "P2647", "P2651", "P2652"),
        "On many K-series Hondas of the 2000s, Honda traced this code to the VTEC oil pressure switch, called the rocker arm oil pressure switch. " +
            "Test: check the oil level first. Fix: a new switch and O-ring, tightened to 22 newton meters.",
        Bulletin("Honda", "13-021", 10052884),
    ),
    PlaybookVariant(
        listOf(acuraCar("RSX", 2002..2002)),
        codes("P0341"),
        "On 2002 RSXs, Acura traced P0341 to a VTC oil control solenoid valve that sticks or is contaminated, so the intake cam timing is off. " +
            "Test: check the oil, then take the solenoid valve out and look for grit. Fix: an engine software update, and a new valve if needed.",
        Bulletin("Acura", "02-035", 10000423),
    ),
    PlaybookVariant(
        listOf(civicCar(2002..2002, 2.0), hondaCar("CR-V", 2002..2002)),
        codes("P0341"),
        "On 2002 Civic Sis and CR-Vs, Honda traced P0341 to a VTC oil control solenoid valve that sticks or is contaminated. Test: check the " +
            "oil, then take the solenoid valve out and look for grit. Fix: an engine software update, and a new valve if needed.",
        Bulletin("Honda", "02-041", 10000685),
    ),
    PlaybookVariant(
        listOf(hondaCar("CR-V", 2005..2009)),
        codes("P1009"),
        "On 2005-2008 CR-Vs and some early 2009s, Honda found the engine software can see a cam timing fault that is not there and set P1009. " +
            "Check the oil level, then ask a dealer about the software update before you buy cam timing parts.",
        Bulletin("Honda", "08-089", null),
    ),
    PlaybookVariant(
        listOf(acuraCar("RSX", 2004..2006)),
        codes("P1077"),
        "On 2004-2005 RSXs and a few 2006s, Acura traced P1077 to an intake runner solenoid valve that sticks. Test: after the repair, hold " +
            "3,000 rpm in neutral until the radiator fan comes on, and see whether the code returns. Fix: a new solenoid valve.",
        Bulletin("Acura", "05-039", 10017990),
    ),
    PlaybookVariant(
        listOf(hondaCar("CR-V", 2004..2006)),
        codes("P1077"),
        "On 2004-2005 CR-Vs and some 2006s, Honda traced P1077 to an intake runner solenoid valve that sticks. Test: after the repair, hold 3,000 rpm in " +
            "neutral until the radiator fan comes on, and see whether the code returns. Fix: a new solenoid valve.",
        Bulletin("Honda", "05-052", 10017772),
    ),
    PlaybookVariant(
        listOf(acuraCar("RSX", 2002..2005)),
        codes("P0122"),
        "On 2002-2004 RSXs and some 2005s, Acura found some throttle position sensors were built with contamination inside, which sets P0122. " +
            "Test: watch the throttle reading for a sudden drop as you press the pedal slowly. Fix: a new throttle body, then the idle relearn.",
        Bulletin("Acura", "04-010", 10008370),
    ),
    PlaybookVariant(
        listOf(hondaCar("CR-V", 2002..2004)),
        codes("P0122"),
        "On 2002-2004 CR-Vs, Honda found some throttle position sensors were built with contamination inside, which sets P0122. " +
            "Test: watch the throttle reading for a sudden drop as you press the pedal slowly. Fix: a new throttle body, then the idle relearn.",
        Bulletin("Honda", "04-008", 10008369),
    ),
    PlaybookVariant(
        listOf(acuraCar("RSX", 2002..2002)),
        codes("P1163"),
        "On the 2002 RSX Type S, Acura fixed P1163 with an engine software update. Ask a dealer whether the car has it before you buy an " +
            "air-fuel sensor.",
        Bulletin("Acura", "02-034", 10000422),
    ),
    PlaybookVariant(
        listOf(acuraCar("RSX", 2002..2002)),
        codes("P1122", "P1163"),
        "On the base 2002 RSX, Acura fixed P1122 and P1163 with an engine software update. Ask a dealer whether the car has it before you " +
            "buy sensors.",
        Bulletin("Acura", "01-038", null),
    ),
    PlaybookVariant(
        listOf(hondaCar("CR-V", 2002..2003)),
        codes("P1163"),
        "On 2002-2003 CR-Vs, Honda fixed P1163 with an engine software update. Ask a dealer whether the car has it before you buy an " +
            "air-fuel sensor.",
        Bulletin("Honda", "04-013", 10008371),
    ),
    PlaybookVariant(
        listOf(civicCar(2001..2002, 1.7), hondaCar("Accord", 2001..2001)),
        codes("P0128", "P1486"),
        "On 2001-2002 Civics and 2001 Accords, Honda found the engine computer can misjudge a normal warm-up. Test: if the heater blows hot " +
            "and the temperature gauge reads normal, leave the thermostat alone. Fix: an updated engine computer or software.",
        Bulletin("Honda", null, 10004966),
    ),
    PlaybookVariant(
        listOf(acuraCar("RSX", 2005..2006), acuraCar("TSX", 2006..2006)),
        codes("P0116"),
        "On 2005-2006 RSXs and 2006 TSXs, Acura fixed P0116 with an engine software update. Check that the coolant temperature reads normal, " +
            "then ask a dealer about the update before you buy a sensor.",
        Bulletin("Acura", "06-023", null),
    ),
    PlaybookVariant(
        listOf(acuraCar("RSX", 2005..2006)),
        codes("P1172", "P2A00"),
        "On 2005-2006 RSXs, Acura found moisture can damage the front air-fuel sensor while it warms up. Fix: an engine software update and " +
            "a new sensor. The update waits for the exhaust to dry before it heats the sensor.",
        Bulletin("Acura", "07-019", null),
    ),
    PlaybookVariant(
        listOf(acuraCar("TSX", 2004..2006)),
        codes("P1172", "P2A00"),
        "On 2004-2006 TSXs, Acura found moisture can damage the front air-fuel sensor while it warms up. Fix: an engine software update and " +
            "a new sensor. The update waits for the exhaust to dry before it heats the sensor.",
        Bulletin("Acura", "08-012", null),
    ),
    PlaybookVariant(
        listOf(acuraCar("RSX", 2002..2002)),
        codes("P1457"),
        "On early 2002 RSXs, Acura found the EVAP bypass solenoid valve can react too slowly, mostly in cold weather, and set P1457. Fix: a " +
            "new bypass solenoid valve.",
        Bulletin("Acura", "02-032", null),
    ),
    PlaybookVariant(
        listOf(acuraCar("RSX", 2002..2004)),
        codes("P1457"),
        "On 2002-2004 RSXs, Acura found the EVAP solenoid valve, also called the fuel vent module, can get blocked and set P1457. Test: a " +
            "shop scan tool runs the EVAP function test on that valve. Fix: Acura's valve kit. The fuel tank comes off for this, so leave it to a shop.",
        Bulletin("Acura", "08-0101", null),
    ),
    PlaybookVariant(
        listOf(hondaCar("CR-V", 2002..2004), hondaCar("S2000", 2002..2003)),
        codes("P1456"),
        "On 2002-2004 CR-Vs and 2002-2003 S2000s, Honda found the fuel cap can bind in the filler pipe threads and not seal. Test: turn the " +
            "cap in. It should spin freely until its seal touches the pipe. Fix: a new filler pipe if the cap drags. That pipe runs to the fuel " +
            "tank, so leave it to a shop.",
        Bulletin("Honda", "04-002", 10011094),
    ),
    PlaybookVariant(
        listOf(civicCar(2001..2005, 1.7), civicCar(2002..2005, 2.0), hondaCar("CR-V", 2002..2004)),
        codes("P1298"),
        "On 2001-2005 Civics and 2002-2004 CR-Vs, Honda traced P1298 to a bad solder joint inside the electric load detector in the " +
            "under-hood fuse box. $DETECTOR_BATTERY_FIRST Fix: a new detector.",
        Bulletin("Honda", "05-006", 10017631),
    ),
    PlaybookVariant(
        listOf(hondaCar("Accord", 2003..2004), hondaCar("Element", 2003..2004), civicCar(2001..2004), hondaCar("CR-V", 2002..2004)),
        codes("P0171"),
        "On early 2000s Hondas with a MAP sensor, Honda says to rule that sensor out for P0171. Test: if the short-term fuel trim is above plus 5 " +
            "percent, turn the engine off and the key on, and compare the manifold pressure with the barometric pressure. They " +
            "should match. Fix: a new MAP sensor if they do not.",
        Bulletin("Honda", null, 10015277),
    ),
    PlaybookVariant(
        listOf(civicCar(2001..2005)),
        codes("P0497"),
        "On 2001-2005 Civics, Honda says a fuel tank pressure sensor that reads wrong can set P0497. Test: with the sensor's hoses off and the " +
            "key on, a scan tool should show 2.45 to 2.55 volts. Fix: a new sensor if it does not.",
        Bulletin("Honda", null, 10018251),
    ),
    PlaybookVariant(
        listOf(acuraCar("RSX", 2002..2005), acuraCar("TSX", 2004..2005)),
        codes("P0706", "P1706"),
        "On automatic RSXs and TSXs of these years, Acura found the range switch can sit loose on the transmission shaft. Test: with the " +
            "parking brake set and a foot on the brake, watch whether the gear light flickers as you move the lever. Fix: a shop takes off the " +
            "switch, spreads the shaft's flats to 6.1 millimeters, and refits it.",
        Bulletin("Acura", null, 10014766),
    ),
    PlaybookVariant(
        listOf(hondaCar("CR-V", 2002..2003)),
        codes("P1706"),
        "On 2002-2003 CR-Vs, Honda found the shift cable's control pin can corrode, so the lever is stiff, the D light blinks, and P1706 sets. " +
            "This is a safety recall, number 03V-274, so a Honda dealer fixes it for free. The lever may not reach Park, and the car can roll away. " +
            "Set the parking brake every time you stop until it is fixed.",
        Bulletin("Honda", null, 10003047),
    ),
    PlaybookVariant(
        listOf(hondaCar("Accord", 2003..2003, liters = 2.4), hondaCar("Element", 2003..2003)),
        codes("P2A00"),
        "On 2003 four-cylinder Accords and Elements, Honda traced P2A00 to a faulty front air-fuel sensor. Fix: a new sensor made for the car.",
        Bulletin("Honda", "03-027", 10001627),
    ),
    PlaybookVariant(
        listOf(hondaCar("Accord", 2008..2009, liters = 2.4)),
        codes("P0302", "P0303", "P0339"),
        "On 2008 four-cylinder Accords and some 2009s, Honda found a weak battery that cranks slowly can set P0339, sometimes with misfire codes. " +
            "Test: check the battery first. Fix: an engine software update and a crank sensor relearn, not a new sensor.",
        Bulletin("Honda", "09-050", null),
    ),
    PlaybookVariant(
        listOf(hondaCar("Element", 2007..2008)),
        codes("P0111", "P2183"),
        "On 2007-2008 Elements, Honda found sun on the parked car can heat one sensor more than the others and set this code. Fix: an engine " +
            "software update, not a new sensor.",
        Bulletin("Honda", "09-089", null),
    ),
    PlaybookVariant(
        listOf(hondaCar("Accord", 2003..2004, liters = 2.4), hondaCar("Element", 2003..2004)),
        codes("P0507"),
        "On 2003-2004 four-cylinder Accords and Elements, Honda fixed P0507 with an engine software update. Look for a vacuum leak first, " +
            "then ask a dealer about the update.",
        Bulletin("Honda", "06-040", null),
    ),
    PlaybookVariant(
        listOf(hondaCar("Element", 2005..2006)),
        codes("P0420"),
        "On 2005-2006 Elements with a manual gearbox, Honda found the engine software can misjudge a good catalytic converter and set P0420. Ask " +
            "a dealer about the software update before you buy a converter. If the code returns after the update, the converter itself is bad.",
        Bulletin("Honda", "08-002", null),
    ),
    PlaybookVariant(
        listOf(hondaCar("Accord", 2003..2004, liters = 2.4), hondaCar("Element", 2003..2004)),
        codes("P0606"),
        "On 2003-2004 four-cylinder Accords and Elements, Honda found the engine computer can read low battery voltage as its own failure and set " +
            "P0606. A jump start with the key on can set it too. Test: charge and test the battery, clear the code, and see whether it returns. " +
            "Fix: an engine software update, not a new computer.",
        Bulletin("Honda", "04-048", 10011250),
    ),
    PlaybookVariant(
        listOf(civicCar(2006..2008)),
        codes("P0606"),
        "On 2006-2008 Civics, Honda found aftermarket spark plugs with a built-in capacitor can cause electrical noise that sets P0606. Test: pull " +
            "a plug and check its brand and number. Fix: fit the plugs that Honda lists, clear the code, and see whether it returns, before you " +
            "buy an engine computer.",
        Bulletin("Honda", "A15120C", 10099946),
    ),
    PlaybookVariant(
        listOf(
            hondaCar("Accord", 2008..2008, liters = 2.4),
            hondaCar("CR-V", 2007..2008),
            hondaCar("Civic", 2007..2008, liters = 1.8),
            hondaCar("Odyssey", 2007..2008),
            hondaCar("Pilot", 2007..2008),
            hondaCar("Ridgeline", 2007..2008),
        ),
        codes("P0962", "P0963", "P0966", "P0967", "P0970", "P0971"),
        "On these 2007-2008 automatic Hondas, Honda traced this code to a fault inside the engine computer, not to the transmission. Ask a shop to " +
            "rule out the wiring to the pressure solenoids, then have a dealer replace and program the computer before anyone opens the transmission.",
        Bulletin("Honda", "09-047", null),
    ),
    PlaybookVariant(
        listOf(hondaCar("CR-V", 2004..2005), civicCar(2004..2005)),
        codes("P0706", "P1706"),
        "On some automatic 2004-2005 CR-Vs and Civics, Honda found worn contacts inside the transmission range switch. The engine may not crank at " +
            "times. Test: with a foot on the brake, try to start it in Park, then in Neutral. If it cranks only in Neutral, suspect the switch. " +
            "Fix: a new range switch.",
        Bulletin("Honda", "05-058", 10017771),
    ),
)
