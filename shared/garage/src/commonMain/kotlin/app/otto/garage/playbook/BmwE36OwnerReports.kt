package app.otto.garage.playbook

internal val BMW_E36_OWNER_REPORTS = listOf(
    PlaybookVariant(
        E36_SIXES + E36_M3,
        codes("P0171", "P0174"),
        "On E36 sixes, the first place to look for an air leak is the rubber intake boot at the throttle, which often " +
            "cracks with age. Next come the throttle body gasket, the intake manifold gaskets, and the crankcase breather " +
            "hoses. Test: watch the fuel trims. If they are high at idle and drop toward zero at 2,500 rpm, air is leaking in. " +
            "Then take the boot off and flex it, since cracks hide in the folds. A smoke test finds the rest. Fix: replace the " +
            "boot, gasket, or hose that leaks.",
        OwnerReports(listOf("https://www.pelicanparts.com/bmw/techarticles/101-Projects-12-Intake-Manifold/101-Projects-12-Intake-Manifold.htm")),
    ),
    PlaybookVariant(
        E36_SIXES + E36_M3,
        codes("P0340", "P0341", "P0344"),
        "On E36 sixes, owners trace this code to the cam sensor, and some report that a new aftermarket sensor brought the " +
            "code back within a few starts or a few weeks. A genuine BMW sensor fixed it. Test: ask whether the sensor was ever " +
            "replaced, and with what brand. Then check the wires where they leave the sensor, because the insulation crumbles " +
            "and they touch. Fix: a genuine sensor and a new O-ring. If the car still stalls, suspect the crankshaft sensor " +
            "next, which was the cause on one 1998 328.",
        OwnerReports(
            listOf(
                "https://www.bimmerforums.com/forum/showthread.php?p=30231495",
                "https://www.bimmerforums.com/forum/archive/index.php/t-2465724.html",
            ),
        ),
    ),
    PlaybookVariant(
        E36_SIXES + E36_M3,
        codes("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306"),
        "On E36 sixes, a leaking valve cover gasket fills the spark plug wells with oil, which fouls the plugs. After " +
            "recent plug or coil work, also check the grounds: two of the six coils have small ground straps that must go back " +
            "on the cylinder head. Test: pull the misfiring cylinder's coil, look for oil in the well, and check that both " +
            "straps are tight. Then swap that coil with a neighbor and see if the misfire count moves with it. Fix: the gasket " +
            "with its two plug well seals, new plugs, or the bad coil.",
        OwnerReports(
            listOf(
                "https://www.pelicanparts.com/BMW/techarticles/E36-Spark-Plugs/E36-Spark-Plugs.htm",
                "https://www.pelicanparts.com/BMW/techarticles/E36-valve-cover/E36-Valve-Cover.htm",
                "https://bmwtuning.co/m52-engine-problems/",
            ),
        ),
    ),
    PlaybookVariant(
        E36_SIXES + E36_M3,
        codes("P0505", "P0506", "P0507"),
        "E36 sixes have a cable throttle and a separate idle control valve. Owners find that dirt builds up in the valve " +
            "until it sticks, so the idle hunts, sputters, or stalls. Test: read the fuel trims at a warm idle. High trims mean " +
            "a vacuum leak, so find that first, starting with the intake boot. If the trims are normal, take the valve out and " +
            "see if it is stuck or full of carbon. It is awkward to reach. Fix: clean the valve, or replace it if it still " +
            "sticks.",
        OwnerReports(
            listOf(
                "https://bmwtuning.co/m52-engine-problems/",
                "https://www.pelicanparts.com/bmw/techarticles/101-Projects-12-Intake-Manifold/101-Projects-12-Intake-Manifold.htm",
            ),
        ),
    ),
    PlaybookVariant(
        M44_FOURS,
        codes("P0171"),
        "On the 1.9 liter M44 four, owners point to the crankcase vent valve and its hose, and one BMW site has seen the " +
            "rubber tubing around the idle control valve fall apart. One owner's idle got much smoother after a new vent valve. " +
            "Test: watch the fuel trims at idle and at 2,500 rpm. If they are high only at idle, air is leaking in. Then get a " +
            "smoke test, because these leaks are hard to see. Fix: a new vent valve with its hose, and any tubing that is soft " +
            "or split.",
        OwnerReports(
            listOf(
                "https://bimmersport.co.nz/topic/65287-m44-engine-vacuum-leak-help",
                "https://www.unixnerd.co.uk/m42.html",
            ),
        ),
    ),
    PlaybookVariant(
        M44_FOURS,
        codes("P0340", "P0341", "P0344"),
        "On the 1.9 liter M44 four, owners call the cam sensor a known weak spot. A bad one brings a rough idle and high " +
            "fuel use, and it can fail before any code sets. One owner replaced cheap aftermarket sensors again and again. " +
            "Test: ask whether the sensor was ever replaced, and with what brand. Then check its cable, which runs under the " +
            "intake manifold, for damage. Fix: a genuine BMW cam sensor. If that does not help, have a shop check the cam " +
            "timing and the sensor plate on the intake cam.",
        OwnerReports(listOf("https://zroadster.org/threads/some-m44-help-please.21480")),
    ),
)
