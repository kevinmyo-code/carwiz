package app.otto.garage.playbook

import app.otto.model.Fuel

internal val OWNER_REPORTED_VARIANTS = listOf(
    PlaybookVariant(
        listOf(CarMatch("Jeep", setOf("Cherokee"), 1996..2001, liters = 4.0)),
        codes("P0171", "P0174"),
        "On the XJ Cherokee 4.0, owners trace lean codes to air leaking past a fuel injector O-ring that is torn or not seated, " +
            "often after injector work, and to the crankcase vent hose, its grommets, or the throttle body bellows. Test: with " +
            "the engine idling and the hood up, listen for a faint whistle along the fuel rail and the intake; a smoke test is " +
            "surer. Fix: new, lubricated injector O-rings, or the leaking hose.",
        OwnerReports(
            listOf(
                "https://www.cherokeeforum.com/f2/p0174-now-rough-idle-255285/",
                "https://www.cherokeeforum.com/f2/beginners-guide-hunting-down-vacuum-leak-101-bad-idle-157146/",
            ),
        ),
    ),
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150", "Explorer"), 2011..2020, liters = 3.5, fuel = Fuel.Gasoline)),
        codes("P0171", "P0174"),
        "On the 3.5L EcoBoost, mechanics report lean codes on both banks from a fuel rail pressure sensor that reads wrong, after " +
            "vacuum leaks are ruled out. Test, at a shop: compare the low side fuel pressure with what the rail sensor reports; a " +
            "big gap points to the sensor. Fix: a Ford rail pressure sensor, then reset the learned fuel trims.",
        OwnerReports(listOf("https://diag.net/discussion/sej4e9hfyzzfp2kpjcpkkoiqei")),
    ),
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2011..2020, liters = 3.5, fuel = Fuel.Gasoline)),
        codes("P0420", "P0430"),
        "On 3.5L EcoBoost F-150s, mechanics report that aftermarket catalytic converters often fail the converter monitor, and " +
            "that only Ford converters cleared the code. Ask whether the converters were ever replaced, and with what. If an " +
            "aftermarket one is fitted, check for exhaust leaks and test the rear oxygen sensors, then expect to need a Ford " +
            "converter.",
        OwnerReports(
            listOf(
                "https://diag.net/discussion/s0znxesjtw4jtpsdgf0xwotfqb",
                "https://diag.net/discussion/sba5dnyz1nlxhkmjy83skh0ivr",
            ),
        ),
    ),
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2011..2020, liters = 3.5, fuel = Fuel.Gasoline)),
        codes("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306"),
        "On the 3.5L EcoBoost, owners trace most misfires to the ignition side, mostly worn or finely cracked spark plugs, and " +
            "change plugs around 50,000 miles instead of the longer interval. Test: pull the plug of the misfiring cylinder and " +
            "look for cracks in the porcelain and a worn gap, or swap its coil with another cylinder and see if the misfire moves.",
        OwnerReports(listOf("https://www.ford-trucks.com/forums/1290565-3-5l-ecoboost-misfires-latest-information.html")),
    ),
    PlaybookVariant(
        listOf(CarMatch("Mitsubishi", setOf("Lancer Evolution", "Lancer Evolution X"), 2008..2015)),
        codes("P0300", "P0301", "P0302", "P0303", "P0304"),
        "On the Evo X, tuners report the stock spark plugs failing, with the porcelain slipping down inside the plug, which " +
            "causes a misfire, knock, and very poor running; the plug maker blames overtightening. Test: pull the plug of the " +
            "misfiring cylinder and look at the porcelain. Fix: new plugs, torqued to the factory 13 ft-lb.",
        OwnerReports(listOf("https://cobbtuning.atlassian.net/wiki/spaces/PRS/pages/557514764/Evolution+X+Spark+Plug+Failure")),
    ),
)
