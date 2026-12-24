package app.otto.garage.playbook

import app.otto.model.Induction

internal val OWNER_REPORTED_VARIANTS = listOf(
    PlaybookVariant(
        listOf(CarMatch("Jeep", setOf("Cherokee"), 1996..2001, liters = 4.0)),
        codes("P0171", "P0174"),
        "On the XJ Cherokee 4.0, owners trace lean codes to air leaking past a fuel injector O-ring that is torn or not seated, " +
            "often after injector work, and to the crankcase vent hose, its grommets, or the throttle body bellows. Test: with " +
            "the engine idling and the hood up, listen for a faint whistle along the fuel rail and the intake; a smoke test is " +
            "surer. Fix: new, lubricated injector O-rings, or the leaking hose. The 4.0 has no MAF sensor to clean: a manifold " +
            "pressure (MAP) sensor measures its air. On an engine like that a leak often raises the idle, so if the idle is not " +
            "high, have the fuel pressure tested too.",
        OwnerReports(
            listOf(
                "https://www.cherokeeforum.com/f2/p0174-now-rough-idle-255285/",
                "https://www.cherokeeforum.com/f2/beginners-guide-hunting-down-vacuum-leak-101-bad-idle-157146/",
                "https://www.cherokeeforum.com/f2/no-maf-sensor-89277/",
                "https://www.vehicleservicepros.com/service-repair/the-garage/article/21183342/fuel-trim-for-diagnostics",
            ),
        ),
    ),
    PlaybookVariant(
        ECOBOOST_35_F150 + CarMatch("Ford", setOf("Explorer"), 2013..2019, liters = 3.5, induction = Induction.Turbocharged),
        codes("P0171", "P0174"),
        "On the 3.5L EcoBoost, mechanics traced lean codes on both banks of two Explorers to a fuel rail pressure sensor that " +
            "reads wrong, after vacuum leaks were ruled out. Test, at a shop: with the engine off and the fuel pump running, the " +
            "rail sensor should read within about 20 psi of the low side fuel pressure; a bigger gap points to the sensor. Fix: a " +
            "Ford rail pressure sensor, then reset the learned fuel trims.",
        OwnerReports(listOf("https://diag.net/discussion/sej4e9hfyzzfp2kpjcpkkoiqei")),
    ),
    PlaybookVariant(
        ECOBOOST_35_F150,
        codes("P0420", "P0430"),
        "On 3.5L EcoBoost F-150s, mechanics report that aftermarket catalytic converters often fail the converter monitor. One " +
            "2016 truck cleared only with Ford converters. Ask whether the converters were ever replaced, and with what. If an " +
            "aftermarket one is fitted, check for exhaust leaks and test the rear oxygen sensors, then expect to need a Ford " +
            "converter.",
        OwnerReports(listOf("https://diag.net/discussion/s0znxesjtw4jtpsdgf0xwotfqb")),
    ),
    PlaybookVariant(
        ECOBOOST_35_F150,
        codes("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306"),
        "On the 3.5L EcoBoost, owners trace most misfires to the ignition side, mostly worn or finely cracked spark plugs, and " +
            "change plugs around 50,000 miles instead of the longer interval. Test: pull the plug of the misfiring cylinder and " +
            "look for cracks in the porcelain and a worn gap, or swap its coil with another cylinder and see if the misfire " +
            "moves.",
        OwnerReports(listOf("https://www.ford-trucks.com/forums/1290565-3-5l-ecoboost-misfires-latest-information.html")),
    ),
    PlaybookVariant(
        listOf(evoX(2008..2015)),
        codes("P0300", "P0301", "P0302", "P0303", "P0304"),
        "On the Evo X, tuners report the stock spark plugs failing, with the porcelain slipping down inside the plug, which " +
            "causes a misfire, knock, and very poor running; the plug maker blames overtightening. Test: pull the plug of the " +
            "misfiring cylinder and look at the porcelain. Fix: new plugs, torqued to the factory 13 ft-lb.",
        OwnerReports(listOf("https://cobbtuning.atlassian.net/wiki/spaces/PRS/pages/557514764/Evolution+X+Spark+Plug+Failure")),
    ),
)
