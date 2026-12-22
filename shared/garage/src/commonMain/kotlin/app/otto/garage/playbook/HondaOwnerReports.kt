package app.otto.garage.playbook

internal val HONDA_OWNER_REPORTS = listOf(
    PlaybookVariant(
        listOf(
            civicCar(2002..2010, 2.0),
            hondaCar("CR-V", 2002..2010),
            hondaCar("Element", 2003..2010),
            hondaCar("Accord", 2003..2007, liters = 2.4),
        ),
        codes("P0341"),
        "A repair trade site reports a Honda bulletin that ties P0341 on 2000s K-series engines to a stretched timing chain, from oil changed " +
            "too rarely. Test: a shop measures how far the chain tensioner's rod sticks out. More than 13.5 millimeters means a stretched " +
            "chain. Fix: a new chain and tensioner.",
        OwnerReports(listOf("https://www.vehicleservicepros.com/tsbs/article/53092288/honda-dtc-p0341-2015-04-10")),
    ),
    PlaybookVariant(
        listOf(acuraCar("TSX", 2004..2008)),
        codes("P0341"),
        "TSX owners report P0341 from a badly stretched timing chain, one on a 2004 car at about 55,000 miles, with hard cold starts. Test: " +
            "check the oil level and history, then have a shop look at the chain tensioner before you buy a cam sensor. Fix: a new chain, " +
            "tensioner, and guides if it is stretched.",
        OwnerReports(
            listOf(
                "https://acurazine.com/forums/1g-tsx-problems-fixes-128/timing-chain-stretch-minor-engine-damage-700308",
                "https://grassrootsmotorsports.com/forum/grm/honda-acura-k24-p0341-code-uh-oh/139116/page1",
            ),
        ),
    ),
    PlaybookVariant(
        listOf(civicTypeR(2001..2011), civicCar(2002..2011, 2.0), acuraCar("RSX", 2002..2006), acuraCar("TSX", 2004..2014)),
        codes("P0011", "P1009"),
        "On K20 and K24 engines, owners and mechanics point to old oil, a sticking VTC solenoid valve, or a worn VTC actuator. Test: check the " +
            "oil first, then listen for a grinding rattle in the first two or three seconds of a cold start, which points to the actuator. " +
            "Fix: fresh oil, then clean the solenoid valve, then the actuator.",
        OwnerReports(
            listOf(
                "https://grassrootsmotorsports.com/forum/grm/vtec-yo-issue-acura-rsx-s/270575/page1",
                "https://jalopnik.com/1998977/honda-k-series-vtc-actuator-rattle/",
            ),
        ),
    ),
    PlaybookVariant(
        listOf(civicTypeR(2001..2005), civicCar(2002..2005, 2.0), acuraCar("RSX", 2002..2004)),
        codes("P1259"),
        "On the early K20 cars, owners report P1259 with an engine that will not rev past about 4,000 rpm. One needed a VTEC oil pressure " +
            "switch, and another was 3.5 quarts low on oil. Test: check the dipstick first. Fix: top up or change the oil, then try the switch.",
        OwnerReports(
            listOf(
                "https://honda-tech.com/forums/sitemap/t-2948499.html",
                "https://www.pistonheads.com/features/ph-buying-guides/honda-civic-type-r-ep3--ph-buying-guide/31713",
            ),
        ),
    ),
    PlaybookVariant(
        listOf(civicTypeR(2006..2011)),
        codes("P2646", "P2647", "P2648", "P2649"),
        "Type R owners of this era find that late or missing VTEC usually means low oil. Test: check the dipstick on level ground at each fuel " +
            "stop, since only about one liter separates the two marks. Fix: top up the oil, clear the code, and then look at the VTEC oil " +
            "pressure switch if it returns.",
        OwnerReports(listOf("https://civictype-r.co.uk/2008/07/16/fn2-faq/")),
    ),
    PlaybookVariant(
        listOf(acuraCar("Integra", 1996..2001), civicCar(1996..2000, 1.6)),
        codes("P1259"),
        "On 1990s VTEC engines, low oil is a very common cause of P1259, and an oil leak at the VTEC solenoid gasket is a common reason the oil " +
            "is low. If the code returns as soon as the key is on, an Integra owner found a failed oil pressure switch. Test: check the " +
            "dipstick, then look for oil under the solenoid by the distributor. Fix: oil, then the switch, then the gasket and its screen.",
        OwnerReports(
            listOf(
                "https://www.motor.com/magazine/pdfs/082010_04.pdf",
                "https://honda-tech.com/forums/acura-integra-6/p1259-engine-off-3277430",
            ),
        ),
    ),
    PlaybookVariant(
        listOf(civicCar(2002..2005, 2.0), acuraCar("RSX", 2002..2004)),
        codes("P1166", "P1167"),
        "On a 2002 Civic Si, an owner cleared P1166 and P1167 with a new front air-fuel sensor. Others warn that cheap universal oxygen sensors " +
            "do not work here. Test: check the heater fuses first. Fix: a wideband air-fuel sensor made for this car.",
        OwnerReports(listOf("https://honda-tech.com/forums/acura-rsx-dc5-honda-civic-ep3-32/ep3-cel-p1166-p1167-1719576/")),
    ),
    PlaybookVariant(
        listOf(civicCar(1996..2000, 1.6)),
        codes("P1381", "P1382"),
        "On 1996-2000 Civics, owners often end up with a new distributor for these codes, since the sensor is built into it. One found the light " +
            "stayed off only after resetting the engine computer. Test: check the distributor plug and wiring first. Fix: the distributor, " +
            "with its timing set by a timing light, then clear the code.",
        OwnerReports(listOf("https://honda-tech.com/forums/honda-civic-del-sol-1992-2000-1/p1381-cylinder-position-intermitten-interruption-3110801/")),
    ),
    PlaybookVariant(
        listOf(hondaCar("Accord", 1998..2002, liters = 2.3)),
        codes("P1381"),
        "On a 2001 four-cylinder Accord, three distributors did not fix P1381, and a new alternator did. Test: have the alternator checked for " +
            "electrical noise before you buy a second distributor.",
        OwnerReports(listOf("https://2carpros.com/questions/ignition-coil-17984167--1696638")),
    ),
    PlaybookVariant(
        listOf(civicCar(1996..2000, 1.6), acuraCar("Integra", 1996..2001)),
        codes("P0300", "P1300", "P1399"),
        "On distributor Hondas, a trade magazine traces many random misfires, stalls, and no-starts to loose wire terminals on the igniter " +
            "inside the distributor. Test: take off the cap and rotor and tug gently on each igniter wire. Fix: crimp a loose terminal so it " +
            "grips and push it fully on, or replace the igniter if it fails its test.",
        OwnerReports(listOf("https://www.motor.com/magazine/pdfs/012008_04.pdf")),
    ),
    PlaybookVariant(
        listOf(civicCar(1996..2000, 1.6)),
        codes("P0505"),
        "On 1996-2000 Civics, owners trace a hunting idle and P0505 to an air leak at the intake manifold gasket or loose manifold bolts, or to " +
            "a dirty idle air control valve. Cleaning the valve helped one car for only a few days. Test: check the manifold bolts, then the joint " +
            "where the manifold meets the head. $MIST_WATER Fix: the leak first, then clean or replace the valve.",
        OwnerReports(
            listOf(
                "https://honda-tech.com/forums/honda-civic-del-sol-1992-2000-1/i-m-gasket-leak-p0505-3337388/",
                "https://honda-tech.com/forums/honda-civic-del-sol-1992-2000-1/fluctuating-idle-issue-3074634/",
                "https://honda-tech.com/forums/honda-civic-del-sol-1992-2000-1/p0505-3142213/",
            ),
        ),
    ),
    PlaybookVariant(
        listOf(acuraCar("Integra", 1996..2001)),
        codes("P0505"),
        "On a 1996 Integra GS-R, an owner cured a surging idle by cleaning the idle air control valve, which is held by two bolts, and its small " +
            "screen. Test: with the valve off, look for a clogged screen. Let the engine cool for two hours first, because two coolant hoses run to " +
            "the valve. Fix: carb cleaner on the valve body and screen, then refit the valve and top up the coolant.",
        OwnerReports(listOf("https://honda-tech.com/forums/acura-integra-6/how-fix-your-iacv-gsr-no-more-surge-idle-surge-fix-2547368/")),
    ),
    PlaybookVariant(
        listOf(hondaCar("CR-V", 2004..2006)),
        codes("P1077"),
        "On a 2004 CR-V with P1077 that came and went, a technician found the runner valve sticking because the intake manifold had warped. Test: " +
            "pull vacuum on the runner valve by hand and see that its reading moves smoothly. Fix: a new intake manifold if the solenoid " +
            "valve is good.",
        OwnerReports(listOf("https://diag.net/discussion/sx27gk0k0rpopm18q5tygvd2ma")),
    ),
)
