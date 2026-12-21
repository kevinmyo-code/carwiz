package app.otto.garage.playbook

private fun xj(years: IntRange, liters: Double? = null) = listOf(CarMatch("Jeep", setOf("Cherokee"), years, liters))

private val MISFIRES = arrayOf("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306")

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
            "90 °F or more. Test: see if it happens only on that hot restart. Fix: an insulating sleeve, part 56028371AA, on " +
            "injector 3.",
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
        "On the 1996-1998 4.0, when plugs, wires, cap, fuel and compression all check out, Chrysler's last step for a misfire code is " +
            "to replace all 12 valve springs, part 53010388, and clean the carbon out of the engine. Leave it until the normal " +
            "checks are done.",
        Bulletin("Chrysler", "18-22-98", 601582),
    ),
    PlaybookVariant(
        xj(1996..1999),
        codes("P1763"),
        "On a 1996-1999 Cherokee with the Chrysler governor-pressure automatic, not the usual Aisin AW4, built before December 18, " +
            "1998, Chrysler found this code can be false and can hold the transmission in third gear for a while. Fix, at a " +
            "transmission shop: rework the valve body, then reprogram the engine computer. Ask which automatic it has first.",
        Bulletin("Chrysler", "18-07-99", 604971),
    ),
    PlaybookVariant(
        xj(1996..1998),
        codes("P0107"),
        "On a 1996-1998 gasoline Cherokee, Chrysler found this code can be false. It sets while coasting downhill at altitude, or off " +
            "road, with the engine above 1,500 rpm. If it came on that way and the MAP sensor and its wiring check out, a dealer " +
            "reprograms the engine computer.",
        Bulletin("Chrysler", "18-03-99", 604104),
    ),
    PlaybookVariant(
        xj(1999..1999),
        codes("P0132", "P0135", "P0138", "P0141", "P1495"),
        "On the 1999 Cherokee, Chrysler says one blown fuse can set these oxygen sensor codes and the leak detection pump code " +
            "together, and they come back until it is fixed. Test: check the fuses under the hood and in the cabin before you buy a " +
            "sensor. If one is blown, look for the short that blew it, such as a damaged oxygen sensor heater or a wire on the " +
            "exhaust, or the new fuse will blow too.",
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
            "Test the battery and clean its terminals and grounds first. If the code comes back with a sound battery, a dealer " +
            "reprograms the engine computer. Only then suspect the crank sensor.",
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
        "On the 1996-1999 4.0, the cam sensor is a pickup inside the distributor, and owners report it failing with a no start or a " +
            "stall. Test: take the distributor cap off, look for a loose or damaged pickup and pulse ring, and check its connector. " +
            "Fix: replace the pickup. The whole distributor is not always needed. If P1391 came alone, check the crank sensor too.",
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
            "leaks into the oil. Test with the engine cold: look for a falling coolant level and milky oil on the cap or dipstick. " +
            "The casting number is on top of the head, near the middle, on the driver side. A shop confirms it with a cooling " +
            "system pressure test with the valve cover off. If there is coolant in the oil, stop driving, since it ruins the " +
            "bearings. Fix: a replacement head.",
        OwnerReports(listOf("https://www.cherokeeforum.com/f2/00-01-xj-cracked-cylinder-head-overview-118922/")),
    ),
    PlaybookVariant(
        xj(1996..2001, liters = 4.0),
        codes("P0133", "P1195"),
        "The 4.0's exhaust manifold is known to crack at its welds. The factory manual lists an exhaust leak as a cause of these slow " +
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
        "On Cherokees with the AW4 automatic, owners trace no crank in Park, dead reverse lights and these codes to grime in the " +
            "neutral safety switch on the passenger side of the transmission. Test: hold the brake and try to start in Neutral. " +
            "Fix: take the switch off, open it, and clean its contacts, or replace it. Otto has a guide for the job.",
        OwnerReports(
            listOf(
                "https://www.cherokeeforum.com/f51/cf-neutral-safety-switch-n-s-s-refresh-how-182998/",
                "https://jeepin.com/?p=107",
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
)

internal val JEEP_VARIANTS: List<PlaybookVariant> = JEEP_BULLETINS + JEEP_OWNER_REPORTS
