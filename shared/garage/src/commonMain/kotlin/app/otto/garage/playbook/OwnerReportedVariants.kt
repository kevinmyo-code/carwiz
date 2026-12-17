package app.otto.garage.playbook

import app.otto.model.Fuel

private val E46_MODELS = setOf("323i", "323Ci", "325i", "325Ci", "325xi", "328i", "328Ci", "330i", "330Ci", "330xi")

internal val OWNER_REPORTED_VARIANTS = listOf(
    PlaybookVariant(
        listOf(CarMatch("BMW", E46_MODELS, 1999..2006), CarMatch("BMW", setOf("3 Series"), 2000..2005)),
        codes("P0171", "P0174"),
        "On E46 3 Series sixes, these codes usually come from aged rubber leaking air: the intake boot between the MAF sensor and " +
            "the throttle, cracked on its underside; the crankcase vent (CCV) hoses; the DISA valve O-ring; the oil filler cap " +
            "seal; or the brake booster hose. Test: look under the intake boot, check the oil cap seal, and listen for a hiss at " +
            "idle; a smoke test finds the rest. Fix: replace the leaking part, often the boot and CCV hoses together.",
        OwnerReports(
            listOf(
                "https://catatwo.github.io/e46vault/problems/vacuum-leaks",
                "https://www.zhpmafia.com/forums/archive/index.php/t-8303.html",
            ),
        ),
    ),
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
)
