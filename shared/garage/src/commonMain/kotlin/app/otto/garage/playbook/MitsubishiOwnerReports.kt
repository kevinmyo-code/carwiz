package app.otto.garage.playbook

internal val MITSUBISHI_OWNER_REPORTS = listOf(
    PlaybookVariant(
        listOf(evoX(2008..2015)) + ralliart(2009..2015),
        codes("P0012", "P0016", "P0017"),
        "On the 2.0 turbo in the Evo X and Ralliart, shops see the timing chain stretch, mostly on cars with overdue oil changes. Some " +
            "stretched chains set no code, and some good chains set one, so it has to be looked at. Test: listen at the timing cover " +
            "for a slapping chain, and note a new rough or lopey idle, which can mean the chain has jumped teeth. Then take the coils " +
            "and valve cover off and read the stretch indicator. Fix: a new timing chain and oil pump chain, with the guides, " +
            "tensioner, and sprockets if they are worn. If the chain is stretched and the idle is rough, do not drive the car, since " +
            "a jumped chain bends valves.",
        OwnerReports(
            listOf(
                "https://roadraceengineering.com/blog/2012/10/15/4b11-timing-chain-good-bad-and-ugly-mostly-ugly-not-so-much-good",
                "https://roadraceengineering.com/blog/?p=4706",
            ),
        ),
    ),
    PlaybookVariant(
        listOf(evoX(2008..2015)) + ralliart(2009..2015),
        codes("P0171"),
        "On the Evo X and Ralliart, tuners often find the black fuel pump relay under the hood worn out. The pump then stays on low " +
            "voltage, and the engine runs lean under boost and can be damaged. They describe the lean running, not this code, so " +
            "treat it as one possible cause, most likely when the car is lean under boost. Test: watch the air-fuel ratio on a wideband gauge, or " +
            "swap the relay with the daytime running light relay and see if the fault moves. A relay that does not rattle can still " +
            "be bad. Fix: the blue relay, part 8627A024. Stay out of boost until it is changed. Late cars may already have a better one.",
        OwnerReports(
            listOf(
                "https://roadraceengineering.com/blog/2012/10/11/black-relays-evo-xralliart/",
                "https://www.amsperformance.com/blog/2009/08/26/attention-evo-x-owners-potential-relay-issue-which-may-cause-your-car-to-run-lean/",
                "https://cobbtuning.atlassian.net/wiki/spaces/PRS/pages/541917315/Evo+X+Fuel+Pump+Relay+Replacement",
            ),
        ),
    ),
    PlaybookVariant(
        listOf(evoX(2008..2015)) + ralliart(2009..2015),
        codes(
            "P1822", "P1823", "P1824", "P1827", "P1828", "P1829", "P182C", "P182D", "P182E", "P1833", "P1834", "P1835", "P1836",
            "P183D", "P1844", "P184B",
        ),
        "On the twin-clutch SST, a repair shop ties shift fork codes to the forks and the magnets on them, which are inside the gearbox, " +
            "more than to the mechatronic. Test: note which gears you have lost. Only odd gears or only even gears left points to a " +
            "fork on the other shaft. Faults across all gears, or only when hot, point to the mechatronic. Check for wrong or overdue " +
            "fluid first. Fix: a gearbox repair if a fork or magnet has failed. Limp mode is for getting home, not for daily driving.",
        OwnerReports(listOf("https://www.sinspeed.co.uk/?p=5920")),
    ),
    PlaybookVariant(
        listOf(evoX(2008..2015)) + ralliart(2009..2015),
        codes("P1876"),
        "On the twin-clutch SST, a repair shop sees this first gear lock-out from two different faults: a failed plunger for first and " +
            "reverse inside the gearbox, or a mechatronic that is blocked or cannot make pressure. Test: check the fluid is the right " +
            "type and not overdue, then have clutch pressure read as asked for and as made. Fix: pay for neither repair until that " +
            "test tells them apart.",
        OwnerReports(listOf("https://www.sinspeed.co.uk/?p=5920")),
    ),
    PlaybookVariant(
        listOf(outlander(2014..2021)),
        codes("P0458"),
        "On 2014-2021 Outlanders, this code is usually a failed purge valve on the intake, or its wiring, and not a loose gas cap. " +
            "Test: with the engine off, unplug the valve and look for bent, green, or loose pins and a damaged wire. Fix: a new purge " +
            "valve, held by two T25 screws, then clear the code. If it comes back, trace the wiring.",
        OwnerReports(listOf("https://www.youcanic.com/diagnosing-a-mitsubishi-outlander/")),
    ),
)
