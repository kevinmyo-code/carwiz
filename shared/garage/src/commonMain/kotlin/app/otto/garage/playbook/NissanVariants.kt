package app.otto.garage.playbook

private fun s14(years: IntRange) = listOf(CarMatch("Nissan", setOf("240SX"), years))

private val NISSAN_BULLETINS = listOf(
    PlaybookVariant(
        s14(1997..1997),
        codes("P0300"),
        "On the 1997 240SX, Nissan found that P0300 can be stored with no roughness that the driver feels. If the normal misfire checks " +
            "find nothing, the cause may be the engine computer, with a part number that starts 23710-81F. Test: check the plugs, cap, " +
            "wires and fuel first. Fix: Nissan's updated engine computer.",
        Bulletin("Nissan", "NTB97-025", 52161),
    ),
    PlaybookVariant(
        s14(1997..1997),
        codes("P0100"),
        "On the 1997 240SX, Nissan found a false airflow sensor code caused by the engine computer. Test: look at the freeze frame. If " +
            "the engine was below 700 rpm when the code set, and the sensor and its wiring check out, suspect the computer. Fix: " +
            "Nissan's updated engine computer.",
        Bulletin("Nissan", "NTB97-059A", 601731),
    ),
    PlaybookVariant(
        s14(1996..1997),
        codes("P0440", "P0443", "P0446", "P0450", "P1445"),
        "On early 1996-1997 240SXs, Nissan traced fuel vapor codes to water getting into the charcoal canister and its valves. Test: take " +
            "the vent valve off the canister and look for rust and water. It should click and seal when it is powered. A canister " +
            "that holds water, or weighs over 4 pounds, is bad. Fix: replace the wet parts and fit Nissan's water separator kit.",
        Bulletin("Nissan", "NTB97-078", 600628),
    ),
    PlaybookVariant(
        s14(1996..1997),
        codes("P0443", "P0446", "P0450", "P1445"),
        "Nissan also found insect nests blocking the vapor system on the 1996-1998 240SX. Test: pull the hoses between the fresh air inlet " +
            "and the charcoal canister and look inside. Fix: clear the nest and fit the inlet elbow that has a mesh screen, then " +
            "work through any code that comes back.",
        Bulletin("Nissan", "NTB98-029A", 601728),
    ),
    PlaybookVariant(
        s14(1998..1998),
        codes("P0450", "P1444", "P1446", "P1493"),
        "On the 1998 240SX, Nissan found insect nests blocking the vapor system. Test: pull the hoses between the fresh air inlet and the " +
            "charcoal canister and look inside. Fix: clear the nest and fit the inlet elbow that has a mesh screen, then work " +
            "through any code that comes back.",
        Bulletin("Nissan", "NTB98-029A", 601728),
    ),
    PlaybookVariant(
        s14(1996..1997),
        codes("P0443", "P0446", "P0450"),
        "On the 1996-1997 240SX, Nissan also traced these codes to the vapor pressure sensor. Test: have a shop test that sensor and " +
            "its wiring first. Fix: Nissan's updated sensor, only if the old one fails.",
        Bulletin("Nissan", "NTB97-027", null),
    ),
    PlaybookVariant(
        s14(1995..1996),
        codes("P0120", "P0510", "P0731", "P0732", "P0733"),
        "On the 1995-1996 240SX automatic that still drives normally, Nissan traced these codes to the throttle position sensor, not the " +
            "transmission. Test: warm the engine up, switch it off, and turn the key back on. Press the pedal, let it up slowly, and " +
            "wait 5 seconds, a few times over. If the sensor's closed voltage comes back higher than before, it is bad. Fix: " +
            "replace and adjust the sensor, then have its idle position learned again.",
        Bulletin("Nissan", "NTB98-024a", 602818),
    ),
    PlaybookVariant(
        s14(1996..1998),
        codes("P0731", "P0732", "P0733"),
        "On the 1996-1998 240SX automatic with gear codes and no shifting trouble, Nissan says to check the throttle position sensor before " +
            "the transmission. Test: coast down from 40 mph with your foot off the pedal. If the sensor climbs above 1.0 volt, it " +
            "is bad. Fix: replace and adjust the sensor, then have its idle position learned again.",
        Bulletin("Nissan", "NTB97-028", 52171),
    ),
    PlaybookVariant(
        s14(1998..1998),
        codes("P1491"),
        "On 1998 models, Nissan says to see first if the vacuum cut valve, a white plastic valve near the fuel tank, was fitted upside down. " +
            "Then measure the vapor pressure sensor: about 3.36 volts with the key on. If it falls by 0.04 volts or more once " +
            "the engine starts, the purge volume valve may be leaking.",
        Bulletin("Nissan", "NTB02-033", null),
    ),
    PlaybookVariant(
        s14(1995..1995),
        codes("P1336"),
        "On the 1995 240SX, Nissan traced this code to electrical noise in the crank sensor's wire. Test: the sensor should measure 166 to 204 " +
            "ohms, and its wiring should be sound. If both are, separate its pink wire from the yellow and red wire and the " +
            "injector wires near the engine computer by about 1 centimeter.",
        Bulletin("Nissan", "NTB95-050", null),
    ),
    PlaybookVariant(
        s14(1995..1998),
        codes("P0120", "P0510", "P0731", "P0732", "P0733", "P0734", "P1447", "P1705"),
        "Nissan says that a closed throttle switch set wrong can cause this code on the 1995-1998 240SX. The switch is inside the throttle " +
            "position sensor. Test: with the engine warm and off, measure across the switch. It should be closed with a 0.010 inch " +
            "feeler gauge under the throttle stop, and open with a 0.016 inch one. Fix: turn the sensor until both are right, then " +
            "have its idle position learned again.",
        Bulletin("Nissan", "NTB99-053b", 632164),
    ),
)

private val NISSAN_OWNER_REPORTS = listOf(
    PlaybookVariant(
        s14(1995..1998),
        codes("P0300", "P0301", "P0302", "P0303", "P0304"),
        "On the 240SX's KA24DE, owners trace a rough idle and misfires that move from cylinder to cylinder to the distributor cap: worn " +
            "contacts, or damp and dirt that got past its seal. Test: take the cap off and look for moisture, a dirty seal, " +
            "cracks and burnt contacts. Fix: clean or replace the seal first, since that alone cured one car. Then try a new cap and " +
            "rotor, with fresh plugs and wires if they are old.",
        OwnerReports(
            listOf(
                "https://forums.nicoclub.com/idle-issue-helpful-hint-t202128.html",
                "https://forums.nicoclub.com/chaotic-misfires-on-random-cylinders-ka24de-t588652.html",
            ),
        ),
    ),
)

private fun codeChart(car: String, code: String) =
    "https://charm.li/Nissan-Datsun/$car%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20" +
        "%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/$code/"

private fun obd2Charts(code: String) = listOf("1996/240SX", "1997/240SX%20Coupe", "1998/240SX").map { codeChart(it, code) }

private val NISSAN_MANUAL_FINDINGS = listOf(
    PlaybookVariant(
        s14(1995..1998),
        codes("P0325"),
        "On the 1995-1998 240SX, this code can be stored with the check engine light off, because the knock sensor never turns the light on. " +
            "The sensor is on the engine block. Test: check its connector and wiring and the engine ground first, as Nissan's chart does. Then " +
            "unplug the sensor and measure from its terminal to ground, with a meter that reads past 10 megohms. Nissan gives 500 to 620 " +
            "kilohms at 77 degrees Fahrenheit for 1996-1998, and only says that a 1995 has continuity. Fix: repair the wire, or fit a new " +
            "sensor. Never fit one that was dropped.",
        FactoryManual(
            "1995 to 1998 Nissan 240SX service manuals",
            listOf(
                "https://charm.li/Nissan-Datsun/1995/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Powertrain%20Management/" +
                    "Computers%20and%20Control%20Systems/Knock%20Sensor/Description%20and%20Operation/",
            ) + obd2Charts("P0325"),
        ),
    ),
    PlaybookVariant(
        s14(1996..1998),
        codes("P0400"),
        "On the 1996-1998 240SX, this code usually means that too little exhaust gas flows back. On a 1996 or 1997 it can also mean too much. " +
            "Nissan checks the vacuum hoses before any part. Test: with the engine off and cool, pull the small hoses at the EGR valve and at " +
            "the back pressure valve beside it. Look for a split, a clog, or a loose end. Fix: replace a bad hose. If the hoses are good, test " +
            "the solenoid valve, the EGR valve and the back pressure valve before you buy one.",
        FactoryManual("1996 to 1998 Nissan 240SX service manuals", obd2Charts("P0400")),
    ),
    PlaybookVariant(
        s14(1996..1998),
        codes("P0171"),
        "On the 1996-1998 240SX, Nissan checks for this code in a set order: an exhaust leak ahead of the converter, an air leak between the " +
            "airflow sensor and the engine, the front oxygen sensor's wiring, the fuel pressure, and then the airflow sensor. Test: listen for " +
            "both leaks at idle. Then read the airflow with the engine warm. It should be 1.5 to 4.5 grams per second at idle and 6 to 14 at " +
            "2,500 rpm. Fix: repair the leak first. If the airflow is out of range, check that sensor's plug and the engine grounds before you " +
            "replace it.",
        FactoryManual("1996 to 1998 Nissan 240SX service manuals", obd2Charts("P0171")),
    ),
)

internal val NISSAN_VARIANTS: List<PlaybookVariant> = NISSAN_BULLETINS + NISSAN_MANUAL_FINDINGS + NISSAN_OWNER_REPORTS
