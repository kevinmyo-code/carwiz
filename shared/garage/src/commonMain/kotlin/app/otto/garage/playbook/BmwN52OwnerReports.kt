package app.otto.garage.playbook

internal val BMW_N52_OWNER_REPORTS = listOf(
    PlaybookVariant(
        N52_CARS,
        codes("P0171", "P0174"),
        "On N52 sixes, owners trace lean codes to the crankcase vent valve, a rubber diaphragm built into the plastic valve " +
            "cover, which tears with age. Signs are a whistle or howl at idle, a rough idle, and oil use. Test: with the engine " +
            "warm and idling, ease the oil filler cap off; light suction is normal, but a cap that is hard to pull off points to " +
            "the vent valve. A smoke test finds the other usual leaks: the intake boot, the oil cap seal, and the valve cover " +
            "gasket. Fix: a new valve cover, which comes with the vent valve, and new gaskets, then reset the fuel trim " +
            "adaptations. An early car with a metal cover has a separate vent valve, so check which cover it has before buying " +
            "one.",
        OwnerReports(
            listOf(
                "https://www.turnermotorsport.com/p-22176-valve-cover-kit-e82-128i-e9x-328i-e60-528i-e70-x5-30si-e83-x3-e85-z4-e89-z4-f10-528i-n51n52/",
                "https://www.motor.com/magazinepdfs/102010_02.pdf",
                "https://static.nhtsa.gov/odi/tsbs/2018/MC-10145282-9999.pdf",
            ),
        ),
    ),
    PlaybookVariant(
        N52_CARS,
        codes("P0128"),
        "On N52 sixes, the thermostat is heated electrically, run by the engine computer, and bolted to the electric water " +
            "pump. It usually fails stuck open: slow warm-up and weak heat. Run the thermostat test. Fix: a new thermostat, then " +
            "bleed the cooling system with BMW's procedure. Many owners replace the water pump at the same time, since the pump " +
            "often fails between about 75,000 and 120,000 miles and shares the labor. If the temperature climbs or a coolant " +
            "warning shows, stop driving.",
        OwnerReports(
            listOf(
                "https://rmeuropean.com/bmw-e90-thermostat-replacement.aspx",
                "https://g42.bimmerpost.com/forums/showthread.php?p=18475386",
            ),
        ),
    ),
    PlaybookVariant(
        N52_CARS,
        codes("P0011", "P0012", "P0014", "P0015"),
        "On N52 sixes, a dirty or worn VANOS solenoid is a common cause of these codes. The intake and exhaust solenoids are " +
            "the same part. Test: swap the two solenoids, clear the code, and drive; if the code moves to the other cam, intake " +
            "to exhaust or back, that solenoid is bad. Fix: clean the old oil out of the solenoids or replace the bad one, and " +
            "change the oil if it is overdue. If the code stays on the same cam, don't keep buying solenoids. One 2007 328xi " +
            "needed new VANOS sprockets and a new camshaft bearing strip, so have a shop look there.",
        OwnerReports(
            listOf(
                "https://www.bimmerworld.com/Engine/Engine-Maintenance/VANOS-Camshaft-Solenoid-N51-N52-N54-E82-E90-E92-E60-F10-E83-E70-E85-E89.html",
                "https://g42.bimmerpost.com/forums/showthread.php?p=14956745",
                "https://g42.bimmerpost.com/forums/showthread.php?p=31602335",
            ),
        ),
    ),
    PlaybookVariant(
        N52_CARS,
        codes("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306"),
        "On N52 sixes, a leaking valve cover gasket lets oil pool in the spark plug wells, where it soaks the coils and plugs " +
            "and causes misfires. Test: pull the misfiring cylinder's coil and look for oil in the well and on the coil boot. " +
            "Fix: a valve cover gasket, or a new cover if the old one is warped or its vent valve has failed, and any " +
            "oil-soaked coil or plug.",
        OwnerReports(
            listOf(
                "https://bavmods.com/pages/how-to-replace-spark-plugs-on-bmw-n52-engine-e9x-e8x-e6x-and-more-e-chassis-diy-guide",
                "https://g42.bimmerpost.com/forums/showthread.php?p=22245892",
            ),
        ),
    ),
)
