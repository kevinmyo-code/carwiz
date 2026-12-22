package app.otto.garage.playbook

import app.otto.model.Fuel

internal val BULLETIN_VARIANTS = listOf(
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2018..2018, liters = 2.7)),
        codes("P0171", "P0174", "P0172", "P0175"),
        "On 2018 F-150s with the 2.7L EcoBoost, Ford traced these codes to engine computer software or to direct injection fuel " +
            "injectors leaking down. A dealer updates the software when P2196, P2198, P130D, or a P2BE or P2BF code is also " +
            "stored. Ford replaces the injectors only on trucks built before July 12, 2018 whose fuel rail pressure falls below " +
            "10 psi within 30 seconds of shutting the engine off, so ask for that test before paying for injectors.",
        Bulletin("Ford", "TSB 20-2324", 10180534),
    ),
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2019..2021, liters = 5.0)),
        codes("P0171", "P0174", "P0172", "P0175"),
        "On 2019-2021 F-150s with the 5.0L built on or before March 4, 2021, Ford traced these codes to engine computer software. " +
            "A dealer reprograms the computer and resets its learned values.",
        Bulletin("Ford", "TSB 22-2393", 10225455),
    ),
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2018..2020, liters = 5.0, fuel = Fuel.FlexFuel)),
        codes("P0171", "P0174", "P0172", "P0175"),
        "On 2018-2020 flex fuel F-150s with the 5.0L, Ford says these codes may come from the engine mislearning the ethanol " +
            "blend, often after refueling with only small amounts of fuel, or from a failed part. An earlier Ford message named an " +
            "EVAP purge valve stuck open. Ask how the user refuels, and check the purge valve before buying fuel parts.",
        Bulletin("Ford", "SSM 49050", 10179316),
    ),
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2021..2023, liters = 3.3)),
        codes("P0171"),
        "On 2021-2023 F-150s with the 3.3L, Ford traced P0171 to engine computer software. A dealer reprograms the computer.",
        Bulletin("Ford", "TSB 25-2342", 11020977),
    ),
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2021..2021, liters = 3.5, fuel = Fuel.Gasoline)),
        codes("P0420", "P0430"),
        "On 2021 F-150s with the 3.5L EcoBoost built on or before March 2, 2021, Ford traced these codes to engine computer " +
            "software, not to the converters. A dealer reprograms the computer.",
        Bulletin("Ford", "TSB 21-2087", 10189792),
    ),
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2022..2023, liters = 3.5, fuel = Fuel.Hybrid)),
        codes("P0420", "P0430"),
        "2022-2023 F-150 hybrids with the 3.5L PowerBoost are under Ford Emission Recall 24E04: the converter monitor can set " +
            "these codes when no repair is needed. A dealer reprograms the computer, and replaces a converter if still needed, free.",
        Bulletin("Ford", "Emission Recall 24E04", 11009829),
    ),
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2018..2020, liters = 2.7)),
        codes("P0420", "P0430"),
        "On 2018-2020 F-150s with the 2.7L EcoBoost, Ford says these codes may come from how sensitive the converter monitor is. " +
            "A dealer records each converter's reading, drives a set pattern for about an hour, once, and replaces a converter " +
            "only if its reading does not improve. Ask for that drive before paying for a converter.",
        Bulletin("Ford", "TSB 24-2184", 11001582),
    ),
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2021..2023, liters = 2.7)),
        codes("P0420", "P0430"),
        "On 2021-2023 F-150s with the 2.7L EcoBoost, Ford says these codes can come on falsely from engine computer software. " +
            "A dealer reprograms the computer. Ford says it does not affect driving.",
        Bulletin("Ford", "TSB 26-2067", 11029554),
    ),
    PlaybookVariant(
        listOf(outlander(2014..2016, liters = 2.4)),
        codes("P0171", "P0139"),
        "On 2014-2016 Outlanders with the 2.4L built before late March 2016, Mitsubishi found P0171 can come on falsely when the car " +
            "idles in hot weather, and P0139 can come on falsely too. A dealer updates the engine computer.",
        Bulletin("Mitsubishi", "TSB-16-13-002", 10091904),
    ),
    PlaybookVariant(
        listOf(
            CarMatch("Mitsubishi", setOf("Outlander"), 2008..2010, liters = 2.4),
            CarMatch("Mitsubishi", setOf("Lancer", "Lancer Sportback"), 2009..2010, liters = 2.4),
        ),
        codes("P0420"),
        "On 2008-2010 Outlanders and 2009-2010 Lancers with the 2.4L, Mitsubishi found P0420 can come on falsely from a wrong " +
            "setting in the engine computer, and fixed it with new software at a dealer. For 2010 models it covers federal " +
            "emissions cars only.",
        Bulletin("Mitsubishi", "TSB-12-13-005", 10170690),
    ),
    PlaybookVariant(
        listOf(CarMatch("Mazda", setOf("MX-5", "MX-5 Miata", "Miata"), 2016..2023)),
        codes("P0171"),
        "For 2016-2023 MX-5s, Mazda checks, in order: the air box and filter seated right, the MAF sensor, and the front " +
            "air-fuel sensor. If fuel trims still read lean after that, Mazda replaces the fuel injectors.",
        Bulletin("Mazda", "M-Tip superseding MT-021/17", 10228648),
    ),
    PlaybookVariant(
        listOf(CarMatch("Mazda", setOf("MX-5", "MX-5 Miata", "Miata"), 2016..2018)),
        codes("P0172"),
        "On 2016-2018 MX-5s driven mostly on short trips that never warm the engine, fuel collects in the oil, which Mazda calls " +
            "normal for a direct injection engine. The first longer drive after that can set P0172. Ask about the user's trips, " +
            "and check whether the oil level has risen. Mazda says to check the oil and change it and the filter right away when " +
            "the light comes on, and to change oil more often if the trips stay that short. Test: with the engine warm and " +
            "idling, pull the dipstick out and watch short term fuel trim; a big change points to fuel in the oil.",
        Bulletin("Mazda", null, 10142533),
    ),
    PlaybookVariant(
        listOf(CarMatch("Honda", setOf("CR-V"), 2007..2009)),
        codes("P0134", "P0135", "P0171", "P1157"),
        "On 2007-2008 and some 2009 CR-Vs, Honda found grease from an under-hood fuse box connector can melt, run down the wiring, " +
            "and drip into the front air-fuel sensor's connector. Test: unplug that four-pin connector and look for grease. Fix: a " +
            "new sensor and a short extra harness.",
        Bulletin("Honda", "08-067", 10026826),
    ),
    PlaybookVariant(
        listOf(CarMatch("Honda", setOf("Accord"), 2003..2003)),
        codes("P0171"),
        "On 2003 Accords, Honda found the hose on the intake breather pipe can let the pipe pull off the airflow chamber under " +
            "heavy throttle. On SULEV models that sets P0171. Check that the breather pipe is attached. Honda replaced the pipe and " +
            "hose under a product update, so ask a dealer whether the car had it.",
        Bulletin("Honda", "03-043", 10003060),
    ),
    PlaybookVariant(
        listOf(CarMatch("Honda", setOf("Accord"), 2003..2003, liters = 2.4)),
        codes("P0420"),
        "On 2003 four-cylinder Accords other than the SULEV model, Honda found the engine software can misjudge a good catalytic " +
            "converter and set P0420. Honda says not to replace the converter unless the car has the updated software and the code " +
            "comes back. Ask a dealer whether it has the update.",
        Bulletin("Honda", "03-063", null),
    ),
    PlaybookVariant(
        listOf(CarMatch("Honda", setOf("Element"), 2003..2003)),
        codes("P0420"),
        "On early 2003 Elements with the manual transmission, Honda found some driving can make the engine software misjudge a " +
            "good catalytic converter and set P0420. Honda says not to replace the converter unless the car has the updated software " +
            "and the code comes back. Ask a dealer whether it has the update.",
        Bulletin("Honda", "03-031", null),
    ),
    PlaybookVariant(
        listOf(
            CarMatch("Jeep", setOf("Cherokee"), 1996..1996, liters = 4.0),
            CarMatch("Jeep", setOf("Cherokee"), 1997..1998, liters = 2.5),
        ),
        codes("P0420"),
        "Chrysler recalled 1996 Cherokees with the 4.0L and 1997-1998 Cherokees with the 2.5L in 2006, as emissions recall E22. The " +
            "dealer updates the engine computer, taps the catalytic converter to listen for a rattle, and replaces it free if it " +
            "rattles. Ask a Jeep dealer to check the VIN for E22 before paying for a converter.",
        Bulletin("Chrysler", "Emissions Recall E22", null),
    ),
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2011..2012, liters = 3.5, fuel = Fuel.Gasoline)),
        codes("P0304", "P0305", "P0306", "P0430"),
        "On 2011-2012 F-150s with the 3.5L EcoBoost, water that condenses in the charge air cooler on a long humid highway drive " +
            "can be pulled into the engine under hard acceleration, causing a stumble or misfire. Ford's fix is a revised air " +
            "deflector on the cooler and new engine software, plus the left converter when P0430 is also set. Ask whether it " +
            "happened at full throttle after a damp highway drive.",
        Bulletin("Ford", "TSB 13-8-1", null),
    ),
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2019..2019, liters = 3.5, fuel = Fuel.Gasoline)),
        codes("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306"),
        "On 2019 F-150 Limited trucks with the high output 3.5L EcoBoost built on or before June 1, 2019, Ford traced misfire " +
            "and lost power to a muffler built wrong inside. A dealer replaces the muffler. It covers the Limited only.",
        Bulletin("Ford", "TSB 19-2286", 10165706),
    ),
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2016..2017, liters = 2.7)),
        codes("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306"),
        "On 2016-2017 F-150s with the 2.7L EcoBoost built from April 1, 2016 to January 1, 2017, Ford traced a rough idle and " +
            "misfire, with oil use over a quart in 3,000 miles and sometimes blue smoke after a hot restart, to the cylinder head " +
            "valve guides. A dealer replaces the cylinder heads. Ask how much oil it uses.",
        Bulletin("Ford", "TSB 19-2384", 10169890),
    ),
    PlaybookVariant(
        listOf(outlander(2007..2008, liters = 3.0)),
        codes("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306"),
        "For 2007-2008 Outlander V6s that idle rough after a cool start, at about 50 °F, with these misfire codes, Mitsubishi issued " +
            "engine computer software. Ask a dealer whether the car has it before replacing ignition parts.",
        Bulletin("Mitsubishi", "TSB-08-13-007", 10024797),
    ),
    PlaybookVariant(
        listOf(
            CarMatch("Mitsubishi", setOf("Outlander"), 2013..2013, liters = 2.4),
            CarMatch("Mitsubishi", setOf("Lancer", "Lancer Sportback"), 2011..2011, liters = 2.0),
            CarMatch("Mitsubishi", setOf("Lancer", "Lancer Sportback"), 2013..2013),
            CarMatch("Mitsubishi", setOf("Outlander Sport"), 2011..2011, liters = 2.0),
            CarMatch("Mitsubishi", setOf("Outlander Sport"), 2013..2013, liters = 2.0),
        ),
        codes("P0300"),
        "On some 2011 and 2013 Lancers and Outlander Sports and 2013 Outlanders, Mitsubishi found P0300 can come on falsely: " +
            "from shaking during a rough clutch start when cold, a CVT downshift at high rpm, or a misfire limit set too tight. " +
            "A dealer reprograms the engine computer. On 2.4L cars it covers federal emissions cars only.",
        Bulletin("Mitsubishi", "TSB-13-13-001REV", 10172186),
    ),
    PlaybookVariant(
        N52_CARS,
        codes("P0300", "P0301", "P0302", "P0303", "P0304", "P0305", "P0306"),
        "On BMW sixes with the N51 or N52 engine built from April 2006, BMW found the Bosch ignition coils wear out from " +
            "heating and cooling and cause misfires. At the first failed coil, BMW replaces all six Bosch coils with Delphi " +
            "coils, part 12 13 8 616 153. Test: swap the misfiring cylinder's coil with its neighbor's, clear the code, and " +
            "drive; if the misfire follows the coil, that coil is bad. Then check whether the coils say Bosch or Delphi.",
        Bulletin("BMW", "SI B12 18 14", 10147237),
    ),
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2015..2017, liters = 2.7)),
        codes("P0128"),
        "On 2015-2017 F-150s with the 2.7L EcoBoost, Ford traced P0128, often with other coolant temperature codes, to the " +
            "coolant temperature sensor or the knock sensor wiring. A dealer replaces both sensors.",
        Bulletin("Ford", "SSM 48991", 10177705),
    ),
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2018..2020, liters = 2.7)),
        codes("P0128"),
        "On 2018-2020 F-150s with the 2.7L EcoBoost, Ford says P0128, often with other coolant temperature codes or an engine " +
            "over temperature warning, may come from the coolant temperature sensor's voltage dropping now and then. A dealer " +
            "fits a heater hose that holds the sensor in a new spot, and a jumper harness. If the over temperature warning " +
            "shows, treat it as real until the coolant has been checked.",
        Bulletin("Ford", "TSB 21-2168", 10198582),
    ),
    PlaybookVariant(
        listOf(CarMatch("Mazda", setOf("MX-5", "MX-5 Miata", "Miata"), 2006..2015)),
        codes("P0441", "P0442", "P0455", "P0456"),
        "For 2006-2015 MX-5s, Mazda's leak hunt starts at the fuel cap, which often was not closed right after refueling, and " +
            "can even set P0441. If a shop will test the car, Mazda says not to touch the cap first, so the leak can be found. On " +
            "some early 2006 and 2007 cars the cap itself seals poorly against the filler pipe.",
        Bulletin("Mazda", "01-002/18", 10129576),
    ),
    PlaybookVariant(
        listOf(CarMatch("Acura", setOf("TSX"), 2011..2013), CarMatch("Acura", setOf("ILX"), 2013..2013)),
        codes("P0455", "P0456"),
        "On 2011-2013 TSXs and the 2013 ILX, Acura found the fuel cap gasket grips too hard to seal, so the cap feels loose or " +
            "sticky when tightened. The fix is a new cap.",
        Bulletin("Acura", null, 10118837),
    ),
    PlaybookVariant(
        listOf(CarMatch("Jeep", setOf("Cherokee"), 1999..1999)),
        codes("P0443"),
        "On 1999 Cherokees built before December 18, 1998, Chrysler found electrical noise from the ignition switch can set P0443, " +
            "the EVAP purge solenoid circuit, with a good solenoid. Check the solenoid and its wiring first. If both are good, the fix " +
            "is an engine computer update.",
        Bulletin("Chrysler", "18-35-98", 603111),
    ),
    PlaybookVariant(
        listOf(
            CarMatch("BMW", setOf("128i"), 2010..2012),
            CarMatch("BMW", setOf("135i"), 2011..2012),
            CarMatch("BMW", E9X_328, 2010..2012, liters = 3.0),
            CarMatch("BMW", setOf("335i", "335xi", "335i xDrive"), 2011..2012),
            CarMatch("BMW", setOf("528i", "528xi", "528i xDrive"), 2010..2011),
            CarMatch("BMW", setOf("535i", "535i xDrive"), 2010..2012),
            CarMatch("BMW", setOf("640i"), 2012..2012),
            CarMatch("BMW", setOf("X3"), 2010..2011, liters = 3.0),
            CarMatch("BMW", setOf("X5"), 2010..2012, liters = 3.0, fuel = Fuel.Gasoline),
            CarMatch("BMW", setOf("X6"), 2011..2012, liters = 3.0),
            CarMatch("BMW", setOf("Z4"), 2010..2011, liters = 3.0),
        ),
        codes("P0011", "P0012", "P0014", "P0015", "P0016", "P0017", "P0340", "P0341"),
        "BMW recalled some sixes built from September 2009 to July 2012 because the bolts on the VANOS gears, the cam timing " +
            "adjusters, can loosen or break, so the engine can lose power, stall, or fail to restart. A dealer fits new bolts " +
            "free under NHTSA recall 14V-176 or 23V-707. Have the user check their VIN at nhtsa.gov/recalls or with a BMW dealer " +
            "before paying for anything. Signs are a rattle, lost power, and the check engine light; a BMW scanner shows cam " +
            "timing faults such as 2D5A, 2D5B, 2D60, 2D61, 2D9F, or 2DA1. If a bolt is already loose or broken, BMW replaces " +
            "that VANOS gear and removes any broken pieces, which can mean taking the oil pan off. With a rattle and these " +
            "codes, don't drive it hard, and get it seen soon.",
        BmwBulletin.VanosGearBolts.source,
    ),
)
