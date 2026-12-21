package app.otto.garage.playbook

internal val BMW_B_SERIES_OWNER_REPORTS: List<PlaybookVariant> = listOf(
    PlaybookVariant(
        B46_B48_CARS.madeIn(2016..2019),
        codes("P0128", "P0217"),
        "On B46 and B48 fours, coolant loss is the pattern owners report most, and it often starts with a low coolant " +
            "warning and no puddle. Low coolant can set a thermostat code, and one owner's heater went cold just before " +
            "the engine overheated. The usual leaks are a cracked plastic oil filter housing, seen from about 52,000 " +
            "miles, and the plastic coolant flange under the intake manifold. Test: with the engine cold, check the " +
            "coolant level, then pressure test the system and look below the oil filter housing. Fix: the leaking " +
            "plastic part with new seals, and bleed the system. If the temperature climbs, stop the engine.",
        OwnerReports(
            listOf(
                "https://www.bimmerfest.com/threads/cracked-and-leaking-b48-oil-filter-housing-ofh-at-60k.1403683/",
                "https://www.bimmerfest.com/threads/oil-filter-housing-coolant-leak.1475671/",
                "https://www.bimmerfest.com/threads/b48-oil-filter-housing-coolant-leak-%E2%80%94-solved.1473214/",
                "https://f30.bimmerpost.com/forums/showthread.php?p=31024481",
            ),
        ),
    ),
    PlaybookVariant(
        B58_CARS_AND_SUPRA,
        codes("P0128", "P0217"),
        "On the B58 six, coolant loss is a common owner complaint, but the leak is in a different place on each car. " +
            "Shops and owners name the water pump, the expansion tank and its cap, plastic hose connectors, and the oil " +
            "filter housing. Low coolant can set a thermostat code. Test: with the engine cold, check the level in both " +
            "coolant tanks, look for dried white crust on seams and fittings, and have the system pressure tested before " +
            "anyone buys a part. Fix: the part that leaks. A small top-up over many thousands of miles can be normal. If " +
            "the temperature climbs, stop the engine.",
        OwnerReports(
            listOf(
                "https://www.b58racing.com/guides/b58-common-problems",
                "https://bmwtuning.co/the-5-most-common-bmw-b58-engine-problems/",
                "https://f30.bimmerpost.com/forums/showthread.php?p=32736751",
            ),
        ),
    ),
    PlaybookVariant(
        FIRST_B58_CARS,
        codes("P0171", "P0172"),
        "On the first B58 engine, the crankcase vent valve is a rubber diaphragm under a round plastic cap on the valve " +
            "cover, and it tears with age. Signs are a whistle or squeal at idle, smoke at startup, oil use, a rough " +
            "idle, and a mixture code, lean or rich. Test: with the engine warm and idling, listen at the cap on the " +
            "valve cover, and look for oil around it. Fix: BMW sells the diaphragm as a kit, part 11 12 1 025 447, so a " +
            "car whose valve cover isn't cracked doesn't need the whole cover. The kit fits only this first version of " +
            "the engine.",
        OwnerReports(
            listOf(
                "https://www.b58racing.com/guides/b58-common-problems",
                "https://www.bimmerworld.com/Engine/Engine-Maintenance/PCV-Repair-Kit-Aftermarket-B58A-Engine.html",
                "https://bmwtuning.co/the-5-most-common-bmw-b58-engine-problems/",
            ),
        ),
    ),
    PlaybookVariant(
        B58_CARS_AND_SUPRA,
        codes("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306"),
        "On the B58, a misfire under load is most often worn spark plugs or a weak coil, and a tuned car wears plugs " +
            "faster. BMW's plug interval is 60,000 miles; shops suggest about half that on a tuned car. Test: swap the " +
            "misfiring cylinder's coil with another one, clear the code, and drive the same way. If the misfire moves, " +
            "it's the coil. If it stays, swap the plug next, since owners have found a bad plug that way. Then look at " +
            "the injector, a boost leak, and the front oxygen sensor. Fix: plugs as a set of six. A flashing light means " +
            "ease off now.",
        OwnerReports(
            listOf(
                "https://www.b58racing.com/guides/b58-spark-plugs-and-coils",
                "https://f30.bimmerpost.com/forums/showthread.php?p=30830148",
                "https://bmwtuning.co/bmw-b58-faq/",
            ),
        ),
    ),
    PlaybookVariant(
        B58_CARS_AND_SUPRA,
        codes("P0299"),
        "On the B58, low boost with a sudden loss of power and a loud hiss points to the plastic charge pipe from the " +
            "turbo to the throttle body. It mostly cracks or pops off on tuned cars, and a stock one seldom fails, so on " +
            "a stock car check the joints first. Test: with the engine off, pull on the pipe at the turbo and at the " +
            "throttle body, and look for oil mist and a loose clip. A smoke or pressure test finds the rest. Fix: a new " +
            "O-ring, clip, or pipe. If someone just changed the pipe, suspect the O-ring or the clip.",
        OwnerReports(
            listOf(
                "https://www.b58racing.com/guides/b58-charge-pipe-install",
                "https://bmwtuning.co/b58-chargepipe-upgrade/",
            ),
        ),
    ),
    PlaybookVariant(
        B46_B48_CARS,
        codes("P0299"),
        "On the B46 and B48, the plastic charge pipe from the turbo to the throttle body can crack all at once, not " +
            "slowly, and more boost than stock makes it more likely. It's less common than on older BMW turbo engines. " +
            "Signs are a sudden loss of power and a loud rush of air when you accelerate, and a bad crack can leave the " +
            "car needing a tow. Test: with the engine off, follow the pipe from the turbo to the throttle body and feel " +
            "for a crack or a joint that has come apart. A smoke test finds a small one. Fix: a new pipe, often aluminum.",
        OwnerReports(listOf("https://bmwtuning.co/bmw-b48-charge-pipe-upgrade-guide/")),
    ),
    PlaybookVariant(
        B58_CARS_AND_SUPRA,
        codes("P0014", "P0015"),
        "On tuned B58 cars, owners get an exhaust cam timing fault at high rpm after they add power or a bigger " +
            "high-pressure fuel pump. The cam drives that pump, and owners think the extra load pushes the cam off its " +
            "target. A BMW scanner shows 130716. Test: ask if the car is tuned, then look at the freeze frame. A fault " +
            "only at high rpm under boost fits this. A fault at startup or a steady cruise doesn't, so check the oil " +
            "level and the VANOS parts instead. Fix: owners had their tuner raise oil pressure at high rpm or lower fuel " +
            "pressure.",
        OwnerReports(listOf("https://www.supramkv.com/threads/error-code-130716-vanos-exhaust-control-error-camshaft-is-stuck.17380/post-396674")),
    ),
    PlaybookVariant(
        B58_CARS_AND_SUPRA,
        codes("P0087"),
        "On a tuned B58, the factory high-pressure fuel pump is usually the first part to run out, and ethanol blends " +
            "make it run out sooner. Then fuel pressure falls at full throttle. Test: ask about a tune and how much " +
            "ethanol is in the tank, then read the freeze frame. Low pressure only at high load on a tuned car fits " +
            "this, and going back to the stock tune on pump gas should cure it. Fix: less ethanol, a milder tune, or a " +
            "bigger pump with a tune to match. On a stock car, have a shop test both fuel pumps instead. Don't keep " +
            "pushing a lean engine.",
        OwnerReports(listOf("https://www.b58racing.com/guides/b58-fueling-guide")),
    ),
)
