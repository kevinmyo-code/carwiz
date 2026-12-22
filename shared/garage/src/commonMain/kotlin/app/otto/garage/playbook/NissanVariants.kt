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
    PlaybookVariant(
        s14(1995..1998),
        codes("P0325"),
        "On the 240SX, this code can sit there with the check engine light off, as Nissan's 1995, 1996 and 1998 manuals say. The owner of " +
            "a 1995 felt slow throttle response. The sensor is on the engine block under the intake manifold. Test: check its connector and " +
            "wiring and the engine ground first, since a broken wire sets it too. The sensor should measure 500 to 620 kilohms at " +
            "77 degrees. Fix: repair the wire or replace the sensor. Owners reach it with extensions and leave the manifold on.",
        OwnerReports(
            listOf(
                "https://forums.nicoclub.com/p0325-knock-sensor-replacement-t412881.html",
                "https://forums.nicoclub.com/changing-knock-sensor-ka24de-couple-questions-t417800.html",
            ),
        ),
    ),
    PlaybookVariant(
        s14(1996..1998),
        codes("P0400"),
        "On the 240SX, a former dealer technician says one of the most common causes is the short bent vacuum hose between the EGR valve and the back " +
            "pressure valve beside it. Owners of the older S13 found the same hose split. Test: pull the hose off and look for a " +
            "split or a soft spot. Fix: fit a hose molded with the bend, since a plain one folds shut. If the hose is good, test " +
            "both valves next.",
        OwnerReports(
            listOf(
                "https://forums.nicoclub.com/need-help-with-diagnstic-code-t260555.html",
                "https://forums.nicoclub.com/ka24de-egr-system-t147253.html",
            ),
        ),
    ),
    PlaybookVariant(
        s14(1996..1998),
        codes("P0171"),
        "On a 1996 240SX with this code, the dealer blamed the intake manifold gaskets. A Nissan technician in the same thread says an air " +
            "leak is more common than a bad airflow meter, and names the gasket under the EGR valve too. The car can still run well. " +
            "Test: have a smoke test done, or watch the fuel trims at idle and at 2,500 rpm. A leak shows most at idle. Fix: " +
            "replace the gasket that leaks.",
        OwnerReports(listOf("https://forums.nicoclub.com/error-code-p0171-t109711.html")),
    ),
)

internal val NISSAN_VARIANTS: List<PlaybookVariant> = NISSAN_BULLETINS + NISSAN_OWNER_REPORTS
