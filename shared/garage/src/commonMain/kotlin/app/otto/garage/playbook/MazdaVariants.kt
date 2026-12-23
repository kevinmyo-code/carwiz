package app.otto.garage.playbook

private const val FUEL_PUMP_RECALL =
    "Have the dealer check the VIN for recall 21V-875 too. On some 2018 and 2019 MX-5s the fuel pump can fail and stall the car, and " +
        "the fix is free. Mazda also covers a failed fuel pump for 15 years or 150,000 miles, whichever comes first, on some 2017 to 2019 MX-5s."

private const val INJECTOR_WIRE_RECALL =
    "On a 1999 car, ask a Mazda dealer about recall 98V-066 first. The injector wires can rub through on the EGR pipe and stall the " +
        "engine, and the fix is free."

internal val MAZDA_BULLETIN_VARIANTS = listOf(
    PlaybookVariant(
        listOf(miata(1996..1996)),
        codes("P0470"),
        "On 1996 Miatas, Mazda found the hose to the EGR boost sensor can come off the EGR valve and set P0470. Check that the hose " +
            "is on at both ends. Mazda's fix is a new hose assembly.",
        Bulletin("Mazda", "004/97", 52458),
    ),
    PlaybookVariant(
        listOf(miata(1996..1996)),
        codes("P1794"),
        "On 1996 Miatas, Mazda says to check the ROOM fuse first for P1794. The code sets when that fuse is blown, out of place, or put in after the engine started. " +
            "With the ignition off, take the fuse out and look at it. If it is blown, find out why first. Refit it with the ignition " +
            "still off, start the engine, and clear the code.",
        Bulletin("Mazda", "012/96", null),
    ),
    PlaybookVariant(
        listOf(miata(1997..1997)),
        codes("P0300"),
        "On 1997 Miatas, Mazda says a false misfire code can come from the gap between the crank pulley's toothed plate and the crank " +
            "position sensor. A shop checks it with a feeler gauge at all four teeth and sets it to 0.5 to 0.8 millimeters, or " +
            "replaces the plate if it cannot be set. On early 1997 cars, Mazda also traced the code to the engine computer.",
        Bulletin("Mazda", "006/98", 603852),
    ),
    PlaybookVariant(
        listOf(miata(1999..2000)),
        codes("P0402"),
        "On 1999-2000 Miatas, Mazda traced P0402 to carbon in the EGR port inside the intake manifold, not to the EGR valve. The fix is " +
            "to take off the throttle body and the upper intake and clean the carbon out of the port.",
        Bulletin("Mazda", "01-007/02", 634333),
    ),
    PlaybookVariant(
        listOf(miata(2003..2003)),
        codes("P0456", "P2404"),
        "Mazda ran an emission recall on 2003 Miatas because the check engine light could come on with P0456 or P2404 when nothing was " +
            "wrong. Have a Mazda dealer check whether the recall was done on this car before you hunt for a leak.",
        Bulletin("Mazda", "Emission Recall 1003E", 10002978),
    ),
    PlaybookVariant(
        listOf(miata(2004..2005)),
        codes("P2004"),
        "On 2004-2005 Miatas, Mazda traced P2004 on the first start after a night parked to a small vacuum check valve that sticks. The " +
            "valve feeds the flaps in the intake manifold, so have it checked before the flaps. The fix is the updated check " +
            "valve, which has a yellow mark on its body.",
        Bulletin("Mazda", "01-055/06", null),
    ),
    PlaybookVariant(
        listOf(miata(2006..2006)),
        codes("P0106"),
        "On 2006 MX-5s built before June 1, 2006, Mazda traced P0106 to corrosion inside the MAP sensor, which reads intake manifold " +
            "pressure. The fix is the updated MAP sensor.",
        Bulletin("Mazda", "01-044/06", 10020678),
    ),
    PlaybookVariant(
        listOf(miata(2006..2006)),
        codes("P2407"),
        "On 2006 MX-5s built before August 7, 2006, Mazda's fix for P2407 is new engine computer software. The old software was too " +
            "strict about the current of the pump that tests for fuel vapor leaks. A dealer reprograms the computer, so do this " +
            "before buying a pump.",
        Bulletin("Mazda", "01-037/06", null),
    ),
    PlaybookVariant(
        listOf(miata(2006..2008)),
        codes("P0441"),
        "On 2006-2008 MX-5s built before December 24, 2007, Mazda found that the purge valve can stick closed and set P0441. Test the " +
            "valve for air flow first. If it is stuck closed, the fix is the updated valve. If it is not, the fault is elsewhere, so " +
            "do not buy the valve.",
        Bulletin("Mazda", "01-003/09", null),
    ),
    PlaybookVariant(
        listOf(miata(2006..2008)),
        codes("P0507"),
        "For 2006-2008 MX-5s with a manual transmission built before March 25, 2008, Mazda's fix for P0507 is new engine computer " +
            "software, not a part. A dealer reprograms the computer.",
        Bulletin("Mazda", "01-036/08", 10026042),
    ),
    PlaybookVariant(
        listOf(miata(2010..2012)),
        codes("P2096"),
        "On 2010-2012 MX-5s built before June 22, 2012, Mazda traced P2096 to engine computer software. A dealer reprograms the " +
            "computer, so do this before buying an oxygen sensor or a catalytic converter.",
        Bulletin("Mazda", "01-006/14", 10098202),
    ),
    PlaybookVariant(
        listOf(miata(2013..2013)),
        codes("P0601"),
        "On 2013 MX-5s built from July 23 to November 15, 2012, Mazda traced P0601 to engine computer software. It sets when you press " +
            "the gas in first gear just after slowing down. A dealer reprograms the computer; it does not need replacing for this.",
        Bulletin("Mazda", "01-018/13", 10097405),
    ),
    PlaybookVariant(
        listOf(miata(2016..2016)),
        codes("P0137"),
        "On 2016 MX-5s with an aftermarket alarm, Mazda says to check the rear wiring harness for damage from clip-on wire taps or a cut " +
            "protector tube before replacing the rear oxygen sensor.",
        Bulletin("Mazda", "SA288", 10086522),
    ),
    PlaybookVariant(
        listOf(miata(2016..2021)),
        codes("P2507", "P2610"),
        "On 2016-2021 MX-5s, Mazda says P2507 and P2610 can set when the car is started several times in a row with the 15 amp room fuse " +
            "pulled, as it is for shipping or storage. Check that fuse first. If it was out, refit it, run the engine for more " +
            "than 10 seconds, and clear the codes.",
        Bulletin("Mazda", "01-003/21", 10186696),
    ),
    PlaybookVariant(
        listOf(miata(2019..2019)),
        codes("P061B"),
        "On 2019 MX-5s built before August 29, 2019, Mazda traced P061B with low power to engine computer software that is too " +
            "sensitive. It can set when cranking is cut short, or at full throttle from low engine speed. A dealer reprograms " +
            "the computer. This does not apply if there is also a code for the air flow or intake air temperature sensor. $FUEL_PUMP_RECALL",
        Bulletin("Mazda", "01-008/22", 10218722),
    ),
    PlaybookVariant(
        listOf(miata(2019..2019)),
        codes("P2096", "P2097", "P0524"),
        "On 2019 MX-5s built before August 29, 2019, Mazda traced these codes to engine computer software that keeps the light on after " +
            "the fault has gone. A dealer reprograms the computer. For P0524, which means low oil pressure, stop and check the " +
            "oil level first. Cars registered in California follow a separate Mazda program. $FUEL_PUMP_RECALL",
        Bulletin("Mazda", "01-012/20", 10180595),
    ),
)

internal val MAZDA_OWNER_REPORTS = listOf(
    PlaybookVariant(
        listOf(miata(1996..2005)),
        codes("P0300", "P0301", "P0302", "P0303", "P0304"),
        "On 1996-2005 Miatas, a Miata parts shop calls worn plug wires a surprisingly common cause of misfires, worst in damp " +
            "weather. Test: check the plugs first. Then, outdoors after dark with the engine idling, look for small sparks along the " +
            "wires. Do not touch the wires, and keep your hands, hair, and sleeves clear of the belts and fan. Fix: a full set of plugs " +
            "and a good wire set first, then the coil pack. $INJECTOR_WIRE_RECALL",
        OwnerReports(
            listOf(
                "https://www.mx5parts.co.uk/mx-5-misfire-guide-spark-plugs-leads-coil-packs-and-fuel-checks",
                "https://miata.net/garage/coilpack.html",
            ),
        ),
    ),
    PlaybookVariant(
        listOf(miata(2001..2005, liters = 1.8)),
        codes("P0012"),
        "On 2001-2005 Miatas with the 1.8, owners report P0012 that comes and goes, often while warming up. They suspect weak oil flow " +
            "to the variable valve timing, not a dead part. If the red oil light is on, stop the engine and do not drive. Test: check " +
            "the oil level and age, then have the oil control valve on top of the cam cover tested and its small filter screen " +
            "checked. Fix: fresh oil of the right grade and a clean screen first. If the code stays, have the timing belt checked for " +
            "a loose fit or a jumped tooth.",
        OwnerReports(
            listOf(
                "https://forum.mx5oc.co.uk/t/vvt-problems-on-mk2-5-1-8/19890",
                "https://forum.mx5oc.co.uk/t/p0012/81413",
                "https://diag.net/discussion/sv8ajqwdhsozd4cxvxqgsgiiwj",
            ),
        ),
    ),
    PlaybookVariant(
        listOf(miata(2001..2005, liters = 1.8)),
        codes("P0335", "P1345"),
        "On a 2003 Miata, an owner cured both codes, which came on only with a hot engine, with a new crank position sensor by the crank " +
            "pulley. Another owner found that sensor sitting too far from the pulley's teeth. Test: see if it runs well cold and " +
            "badly hot, then check the sensor's plug and its gap. Fix: set the gap first, then try a new sensor.",
        OwnerReports(listOf("https://forum.mx5oc.co.uk/t/nb-1-8-2-5-engine-fault-when-hot-crank-sensor-fixed-it/99967")),
    ),
    PlaybookVariant(
        listOf(miata(2001..2005, liters = 1.8)),
        codes("P0171"),
        "On 1.8 Miatas of this age, owners chasing P0171 look first at the rubber intake hose between the air filter and the throttle " +
            "body, where one found a large split, then at the PCV valve and the purge valve hoses. Test: with the engine off, bend " +
            "the hose and look for cracks, and check that the clamps are tight. Fix: a new hose, not a new oxygen sensor.",
        OwnerReports(
            listOf(
                "https://forum.mx5oc.co.uk/t/p0171-fault-code/148084",
                "https://forum.mx5oc.co.uk/t/mk2-5-surging-dropping-under-load/115096",
            ),
        ),
    ),
    PlaybookVariant(
        listOf(miata(2006..2015)),
        codes("P0300", "P0301", "P0302", "P0303", "P0304"),
        "On 2006-2015 MX-5s, a Miata parts shop calls the ignition coils on top of each spark plug a known weak point. Test: swap the " +
            "coil from the misfiring cylinder with another one, clear the code, and drive. If the misfire moves with the coil, " +
            "that coil is bad. Fix: replace that coil, and the plugs as a set if they are old.",
        OwnerReports(listOf("https://www.mx5parts.co.uk/mx-5-misfire-guide-spark-plugs-leads-coil-packs-and-fuel-checks")),
    ),
    PlaybookVariant(
        listOf(miata(2006..2006)),
        codes("P0126"),
        "On the 2006 MX-5, an owner and a car writer point to the thermostat when P0126 says the engine runs too cool. Test: watch the " +
            "coolant temperature on a drive from cold. If it climbs slowly and drops at speed, the thermostat is stuck open. The " +
            "coolant temperature sensor is the other suspect. Fix: a new thermostat, which on this car sits behind the throttle body.",
        OwnerReports(
            listOf(
                "https://www.thetruthaboutcars.com/2013/11/piston-slap-the-too-cool-miata/?print=1",
                "https://2008-mx-5-wiring-diagram-and-workshop-manual.pages.dev/src/g5w01/html/id010245815400.html",
            ),
        ),
    ),
    PlaybookVariant(
        listOf(miata(2006..2015)),
        codes("P2009"),
        "On 2006-2015 MX-5s, owners trace P2009 to a small vacuum solenoid that works the flaps in the intake manifold. The car often " +
            "drives normally. Test: check the solenoid's plug and the thin vacuum hoses on it. Fix: replace the solenoid, a cheap " +
            "part. One owner replaced both solenoids, and the code was still gone two years later.",
        OwnerReports(
            listOf(
                "https://forum.mx5oc.co.uk/t/how-urgent-is-p2009-dtc/136282",
                "https://forum.mx5oc.co.uk/t/nc-engine-light-on-p2009-being-thrown/106008",
            ),
        ),
    ),
)
