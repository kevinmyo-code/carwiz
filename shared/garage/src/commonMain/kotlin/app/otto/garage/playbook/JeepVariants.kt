package app.otto.garage.playbook

private fun xj(years: IntRange, liters: Double? = null) = listOf(CarMatch("Jeep", setOf("Cherokee"), years, liters))

private val MISFIRES = arrayOf("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306")

private fun aw4Chart(code: String) =
    "https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/$code/"

private fun aw4Chart2001(code: String) =
    "https://charm.li/Jeep/2001/Cherokee%204WD%20LHD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/$code/"

private const val AW4_SPEED_SENSOR_OHMS =
    "On a 1999 or 2000, measure at the transmission computer's plug: 400 to 1,000 ohms is good, and under 5 is a short. On a 2001, " +
        "measure across the sensor's own two terminals: 500 to 700 ohms is good."

private const val AW4_SHIFT_FAULT_ORDER =
    "Check the fluid level first. Then the factory manual's order: fix any throttle sensor code, in the engine or the transmission " +
        "computer, then any electrical code for that solenoid. Clear the codes, hold a steady 55 mph for 30 seconds on an open " +
        "road, and stop slowly. If it shifts and locks up normally, stop there and check the wiring and plugs. If not, drop the " +
        "pan. Burnt fluid or a lot of debris there means wear inside the transmission. Only when the pan is clean does it " +
        "replace the solenoid, and if that does not cure it, the fault is inside the transmission."

private val JEEP_BULLETINS = listOf(
    PlaybookVariant(
        xj(1999..2001, liters = 4.0),
        codes(*MISFIRES),
        "On the 1999-2001 4.0, Chrysler traced a misfire at 50 to 70 mph under light load, worse below 32 °F, to exhaust valves " +
            "that stop rotating and close slowly from carbon on their stems. Short trips that never pass 3,200 rpm cause it. " +
            "Rule out plugs, coils and injectors first. Test, at a shop: a leak-down test, where over 15 percent on a cylinder " +
            "points to its valves. Fix: turn each exhaust valve a quarter turn, then clean the carbon out of the engine.",
        Bulletin("Chrysler", "09-003-03", 10003538),
    ),
    PlaybookVariant(
        xj(2000..2001, liters = 4.0),
        codes("P0303"),
        "On the 2000-2001 4.0, Chrysler traced a cylinder 3 misfire and 20 to 30 seconds of rough idle after a restart to fuel " +
            "boiling in injector 3, right above the hot exhaust manifold. It shows after a 10 to 20 minute stop in heat of about " +
            "90 °F or more, and fuel with a lot of ethanol makes it worse. Test: see if it happens only on that hot restart. Fix: a " +
            "heat sleeve, part 56028371AA, cut in two and fitted around injector 3, which a shop also turns to 2 o'clock. With the " +
            "engine cold, clear leaves and dirt off the exhaust manifold there, since they can catch fire. Safety recall 02V-104 " +
            "fits a shield for free.",
        Bulletin("Chrysler", "18-031-03", 10003986),
    ),
    PlaybookVariant(
        xj(2000..2001, liters = 4.0),
        codes("P0303"),
        "If the injector 3 sleeve is on and the rough hot restart stays, Chrysler has newer engine computer software that turns the " +
            "cooling fans on sooner. It is for the 4.0 automatic, on a 2001 with 50 state emissions or a 2000 with California " +
            "emissions. The emissions label under the hood says which one it is.",
        Bulletin("Chrysler", "18-039-03", 10005644),
    ),
    PlaybookVariant(
        xj(1996..1998, liters = 4.0),
        codes(*MISFIRES),
        "On the 1996-1998 4.0, when the normal misfire checks of plugs, wires, cap and fuel point to a fault inside the engine, " +
            "Chrysler replaces all 12 valve springs with a revised one, part 53010388, and cleans the carbon out of the " +
            "cylinders. Do the normal checks first.",
        Bulletin("Chrysler", "18-22-98", 601582),
    ),
    PlaybookVariant(
        xj(1996..1999),
        codes("P1763"),
        "On a 1996-1999 Cherokee with Chrysler's RE automatic, not the usual Aisin AW4, built before December 18, 1998, Chrysler found " +
            "this code can be false. A valve body machined a new way from January 1998 raises the pressure, and the " +
            "transmission may hold third gear until you switch the key off and on. Fix: a dealer reprograms the engine " +
            "computer. Ask which automatic it has first.",
        Bulletin("Chrysler", "21-04-00", null),
    ),
    PlaybookVariant(
        xj(1996..1998),
        codes("P0107"),
        "On a 1996-1998 gasoline Cherokee, Chrysler found this code can be false. It sets while coasting downhill at altitude, or off " +
            "road, with the engine above 1,500 rpm. If it came on that way and the MAP sensor and its wiring check out, a dealer " +
            "reprograms the engine computer.",
        Bulletin("Chrysler", "18-08-00", null),
    ),
    PlaybookVariant(
        xj(1999..1999),
        codes("P0132", "P0135", "P0138", "P0141", "P0443", "P0743", "P1495"),
        "On the 1999 Cherokee, Chrysler says oxygen sensors, the leak detection pump, the purge solenoid and the lockup solenoid are often " +
            "replaced for nothing, because a fuse that feeds them is blown or missing. Test: check the small fuse for that " +
            "circuit under the hood and in the dash before you buy a part. If it is blown, look for the short that blew it. A " +
            "damaged oxygen sensor heater can do it.",
        Bulletin("Chrysler", "18-09-99", 606055),
    ),
    PlaybookVariant(
        xj(1998..2001),
        codes("P0442", "P0455", "P0456"),
        "On 1998-2001 Cherokees, Chrysler says a vapor leak code can come from inside the system, from a purge valve stuck open by rust, " +
            "water, dirt or charcoal grains. Check the gas cap and hoses first. Then unplug the purge valve's hoses and look for " +
            "debris. If you find charcoal, replace the canister, the purge valve and the hose between them together.",
        Bulletin("Chrysler", "25-004-01", 620071),
    ),
    PlaybookVariant(
        xj(1996..1997),
        codes("P1398"),
        "On the 1996-1997 Cherokee, Chrysler found this code can be false, set when the engine computer's voltage drops for a moment. " +
            "Cold weather and a car left unused make it worse. Test the battery, and clean its terminals and grounds. If the " +
            "computer still has its old software, a dealer reprograms it. If that does not cure it, suspect the crank sensor.",
        Bulletin("Chrysler", "25-003-01", null),
    ),
)

private val JEEP_OWNER_REPORTS = listOf(
    PlaybookVariant(
        xj(1996..2001, liters = 4.0),
        codes("P0320", "P0335", "P1391"),
        "On the 4.0 Cherokee, the crank position sensor is a common failure: the engine stalls, or it cranks and will not start, " +
            "because the engine computer shuts it off when the signal drops. Test: watch the rpm in the app while cranking. If " +
            "it stays at zero while the engine turns over, suspect the sensor or its connector, on the driver side of the bell " +
            "housing. Fix: a new sensor. Otto has a guide for the job.",
        OwnerReports(
            listOf(
                "https://www.1aauto.com/top-common-engine-problems-1984-2001-jeep-cherokee-suv/video/53347",
                "https://www.cherokeeforum.com/how-tos/a/jeep-cherokee-1984-2001-how-to-replace-crankshaft-position-sensor-398969",
            ),
        ),
    ),
    PlaybookVariant(
        xj(1996..1999, liters = 4.0),
        codes("P0340", "P1391"),
        "On the 1996-1999 4.0, the cam sensor is a pickup inside the distributor, and owners report it failing, one with a no start " +
            "and one with only the light. Test: take the distributor cap off, look for a loose or damaged pickup and pulse ring, and " +
            "check its connector. Fix: replace the pickup. The whole distributor is not always needed. If P1391 came alone, check " +
            "the crank sensor too.",
        OwnerReports(
            listOf(
                "https://www.cherokeeforum.com/f2/cam-sensor-hard-failure-213190",
                "https://www.cherokeeforum.com/f2/p0340-cam-shaft-sensor-175258/?nojs=1",
            ),
        ),
    ),
    PlaybookVariant(
        xj(2000..2001, liters = 4.0),
        codes("P0300", "P0303", "P0304"),
        "The 2000-2001 4.0 with the 0331 cylinder head is known to crack between cylinders 3 and 4, under the valve cover, so coolant " +
            "leaks into the oil. Many of these cracks never cause a misfire, so check the plugs and the coil rail too. Test with the " +
            "engine cold: look for a falling coolant level and milky oil on the cap or dipstick. The casting number is on top of " +
            "the head, near the middle, on the driver side. A shop confirms it with a cooling system pressure test with the valve " +
            "cover off. If there is coolant in the oil, stop driving, since it ruins the bearings. Fix: a replacement head, best the " +
            "later casting marked TUPY.",
        OwnerReports(listOf("https://www.cherokeeforum.com/f2/00-01-xj-cracked-cylinder-head-overview-118922/")),
    ),
    PlaybookVariant(
        xj(1996..1999, liters = 4.0),
        codes("P0133", "P1195"),
        "The 1996-1999 4.0's exhaust manifold is known to crack at its welds. The factory manual lists an exhaust leak as a cause of these slow " +
            "sensor codes, since the leak lets in air ahead of the front oxygen sensor. Test: on a cold start, listen for a tick " +
            "that fades as the engine warms, and look for soot along the welds. Fix the leak before you buy a sensor. A " +
            "manifold with flexible sections resists cracking again.",
        OwnerReports(
            listOf(
                "https://www.1aauto.com/top-common-engine-problems-1984-2001-jeep-cherokee-suv/video/53347",
                "https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/Code%20Descriptions%20%26%20Possible%20Causes/P1195%201%2F1%20O2%20Sensor%20Slow%20During%20Catalyst%20Monitor/",
            ),
        ),
    ),
    PlaybookVariant(
        xj(1996..2001),
        codes("P0705", "P1899"),
        "On Cherokees with the AW4 automatic, owners trace no crank in Park and dead reverse lights to grime in the neutral safety " +
            "switch on the passenger side of the transmission. The factory manual ties these codes to that switch and its wiring. " +
            "Test: hold the brake and try to start in Neutral. " +
            "Fix: take the switch off, open it, and clean its contacts, or replace it. Otto has a guide for the job.",
        OwnerReports(
            listOf(
                "https://www.cherokeeforum.com/f51/cf-neutral-safety-switch-n-s-s-refresh-how-182998/",
                "https://jeepin.com/?p=107",
                "https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/Code%20Descriptions%20%26%20Possible%20Causes/P1899%20Park%2FNeutral%20Switch%20Stuck%20In%20Park%20or%20Gear/",
            ),
        ),
    ),
    PlaybookVariant(
        xj(1997..2001, liters = 4.0),
        codes("P1494"),
        "On the 4.0 Cherokee, an owner cured this code by replacing the cracked rubber vacuum elbow where the leak detection pump's hose " +
            "meets the intake manifold. The factory manual lists that hose as a cause too. Test: follow the thin hose from the " +
            "intake manifold to the pump and flex each rubber end to look for cracks. Do that before you buy a pump.",
        OwnerReports(
            listOf(
                "https://www.cherokeeforum.com/f2/2001-4-0l-cherokee-check-engine-light-p1494-11461/",
                "https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/Code%20Descriptions%20%26%20Possible%20Causes/P1494%20Leak%20Detection%20Pump%20Switch%20or%20Mechanical%20Fault/",
            ),
        ),
    ),
    PlaybookVariant(
        xj(1999..2001, liters = 4.0),
        codes("P0715"),
        "On the 1999-2001 4.0 Cherokee with the AW4 automatic, this code means that the transmission computer sees the output speed sensor " +
            "but not the input one. The factory manual blames the wiring, the plug, the sensor or the computer, not worn gears. Test, " +
            "with the key off: clean the plug, then measure the input sensor. $AW4_SPEED_SENSOR_OHMS If the transmission was " +
            "swapped, check that it has an input sensor at all, since one from 1997 or older has none and sets this code.",
        OwnerReports(
            listOf(
                "https://comancheclub.com/topic/47935-everything-you-ever-wanted-to-know-about-the-aw4/",
                aw4Chart("P0715"),
                aw4Chart2001("P0715"),
            ),
        ),
    ),
    PlaybookVariant(
        xj(1999..2001, liters = 4.0),
        codes("P0720"),
        "On the 1999-2001 4.0 Cherokee with the AW4 automatic, the factory manual blames the output speed sensor's wiring, its plug, the " +
            "sensor or the transmission computer. Test before you buy, with the key off: follow the sensor's wires for melted or " +
            "rubbed spots, clean the plug, then measure the output sensor. $AW4_SPEED_SENSOR_OHMS If the sensor is good, repair the " +
            "wires before you suspect the computer.",
        FactoryManual("1999 to 2001 Jeep Cherokee service manuals", listOf(aw4Chart("P0720"), aw4Chart2001("P0720"))),
    ),
    PlaybookVariant(
        xj(1999..2001, liters = 4.0),
        codes("P0740"),
        "On the 1999-2001 4.0 Cherokee with the AW4 automatic, this code means that the torque converter's lockup did not work as asked. " +
            "$AW4_SHIFT_FAULT_ORDER P1748 and P1749 are the electrical codes for the lockup solenoid.",
        FactoryManual("1999 Jeep Cherokee service manual", listOf(aw4Chart("P0740"))),
    ),
    PlaybookVariant(
        xj(1999..2001, liters = 4.0),
        codes("P0751", "P0756"),
        "On the 1999-2001 4.0 Cherokee with the AW4 automatic, these codes mean that the transmission was in a different gear from the one " +
            "its computer asked for. P0751 is shift solenoid A and P0756 is B. $AW4_SHIFT_FAULT_ORDER P1744 and P1745 are the " +
            "electrical codes for A, and P1746 and P1747 for B.",
        FactoryManual("1999 Jeep Cherokee service manual", listOf(aw4Chart("P0751"), aw4Chart("P0756"))),
    ),
)

internal val JEEP_VARIANTS: List<PlaybookVariant> = JEEP_BULLETINS + JEEP_OWNER_REPORTS
