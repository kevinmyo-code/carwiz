package app.otto.garage.playbook

import app.otto.model.Induction

internal val OWNER_REPORTED_VARIANTS = listOf(
    PlaybookVariant(
        E46_SIXES,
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
        ECOBOOST_35_F150 + CarMatch("Ford", setOf("Explorer"), 2013..2019, liters = 3.5, induction = Induction.Turbocharged),
        codes("P0171", "P0174"),
        "On the 3.5L EcoBoost, mechanics traced lean codes on both banks of two Explorers to a fuel rail pressure sensor that " +
            "reads wrong, after vacuum leaks were ruled out. Test, at a shop: with the engine off and the fuel pump running, the " +
            "rail sensor should read within about 20 psi of the low side fuel pressure; a bigger gap points to the sensor. Fix: a " +
            "Ford rail pressure sensor, then reset the learned fuel trims. $ASK_IF_IT_IS_THE_ECOBOOST",
        OwnerReports(listOf("https://diag.net/discussion/sej4e9hfyzzfp2kpjcpkkoiqei")),
    ),
    PlaybookVariant(
        ECOBOOST_35_F150,
        codes("P0420", "P0430"),
        "On 3.5L EcoBoost F-150s, mechanics report that aftermarket catalytic converters often fail the converter monitor. One " +
            "2016 truck cleared only with Ford converters. Ask whether the converters were ever replaced, and with what. If an " +
            "aftermarket one is fitted, check for exhaust leaks and test the rear oxygen sensors, then expect to need a Ford " +
            "converter. $ASK_IF_IT_IS_THE_ECOBOOST",
        OwnerReports(listOf("https://diag.net/discussion/s0znxesjtw4jtpsdgf0xwotfqb")),
    ),
    PlaybookVariant(
        E46_SIXES,
        codes("P0128"),
        "On E46 sixes, the thermostat sticking open is the usual cause of P0128: slow warm-up, a lukewarm heater, and worse " +
            "fuel economy. Run the thermostat test. Fix: a new thermostat and gasket, then bleed the cooling system. If it sticks " +
            "shut instead and the gauge climbs, stop driving at once.",
        OwnerReports(listOf("https://catatwo.github.io/e46vault/problems/thermostat")),
    ),
    PlaybookVariant(
        ECOBOOST_35_F150,
        codes("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306"),
        "On the 3.5L EcoBoost, owners trace most misfires to the ignition side, mostly worn or finely cracked spark plugs, and " +
            "change plugs around 50,000 miles instead of the longer interval. Test: pull the plug of the misfiring cylinder and " +
            "look for cracks in the porcelain and a worn gap, or swap its coil with another cylinder and see if the misfire " +
            "moves. $ASK_IF_IT_IS_THE_ECOBOOST",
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
    PlaybookVariant(
        N52_CARS,
        codes("P0171", "P0174"),
        "On N52 sixes, owners trace lean codes to the crankcase vent valve, a rubber diaphragm built into the plastic valve " +
            "cover, which tears with age. Signs are a whistle or howl at idle, a rough idle, and oil use. Test: with the engine " +
            "warm and idling, ease the oil filler cap off; light suction is normal, but a cap that is hard to pull off points to " +
            "the vent valve. A smoke test finds the other usual leaks: the intake boot, the oil cap seal, the valve cover " +
            "gasket, and the DISA valve seals on cars that have them. Fix: a new valve cover, which comes with the vent valve, " +
            "and new gaskets, then reset the fuel trim adaptations. An early car with a metal cover has a separate vent valve, " +
            "so check which cover it has before buying one.",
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
            "often wears out around 80,000 miles and shares the labor. If the temperature climbs or a coolant warning shows, " +
            "stop driving.",
        OwnerReports(listOf("https://rmeuropean.com/bmw-e90-thermostat-replacement.aspx", "https://bmwtuning.co/bmw-n52-engine-problems/")),
    ),
    PlaybookVariant(
        N52_CARS,
        codes("P0011", "P0012", "P0014", "P0015"),
        "On N52 sixes, owners trace these codes to a dirty or sticking VANOS solenoid, and overdue oil changes make it worse. " +
            "The intake and exhaust solenoids are the same part. Test: swap the two solenoids, clear the code, and drive; if the " +
            "code moves to the other cam, intake to exhaust or back, that solenoid is bad. Fix: clean the solenoid screens or " +
            "replace the bad solenoid, and change the oil.",
        OwnerReports(listOf("https://bmwtuning.co/bmw-n52-engine-problems/", "https://www.e90post.com/forums/showthread.php?p=8916235")),
    ),
    PlaybookVariant(
        N52_CARS,
        codes("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306"),
        "On N52 sixes, a leaking valve cover gasket lets oil pool in the spark plug wells, where it soaks the coils and plugs " +
            "and causes misfires. Test: pull the misfiring cylinder's coil and look for oil in the well and on the coil boot. " +
            "Fix: a valve cover gasket, often with a new cover since its vent valve fails too, and any oil-soaked coil or plug.",
        OwnerReports(listOf("https://bmwtuning.co/bmw-n52-engine-problems/")),
    ),
)
