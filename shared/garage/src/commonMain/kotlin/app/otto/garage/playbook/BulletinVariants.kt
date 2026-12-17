package app.otto.garage.playbook

import app.otto.model.Fuel

internal val BULLETIN_VARIANTS = listOf(
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2018..2018, liters = 2.7)),
        codes("P0171", "P0174", "P0172", "P0175"),
        "On 2018 F-150s with the 2.7L EcoBoost, Ford traced these codes to engine computer software or to direct injection fuel " +
            "injectors leaking down. A dealer reprograms the computer and replaces the injectors if needed.",
        Bulletin("Ford", "TSB 20-2324", 10180534),
    ),
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2019..2021, liters = 5.0)),
        codes("P0171", "P0174", "P0172", "P0175"),
        "On 2019-2021 F-150s with the 5.0L built on or before March 4, 2021, Ford traced these codes to engine computer software. " +
            "A dealer reprograms the computer and resets its learned values.",
        Bulletin("Ford", null, 10225455),
    ),
    PlaybookVariant(
        listOf(CarMatch("Ford", setOf("F-150"), 2018..2020, liters = 5.0, fuel = Fuel.FlexFuel)),
        codes("P0171", "P0174", "P0172", "P0175"),
        "On 2018-2020 flex fuel F-150s with the 5.0L, Ford says these codes often come from the engine mislearning the ethanol " +
            "blend, after refueling with only small amounts of fuel or with an EVAP purge valve stuck open, rather than from a " +
            "failed fuel part. Check the purge valve first.",
        Bulletin("Ford", "SSM 48573", 10171964),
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
        "On 2018-2020 F-150s with the 2.7L EcoBoost, Ford traced these codes to how sensitive the converter monitor is, and to " +
            "high sulfur fuel. A dealer runs a converter stabilization drive cycle before replacing anything.",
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
        listOf(CarMatch("Mitsubishi", setOf("Outlander"), 2014..2016)),
        codes("P0171"),
        "On 2014-2016 Outlanders, Mitsubishi found P0171 can come on falsely, and fixed it with new engine computer software at " +
            "a dealer.",
        Bulletin("Mitsubishi", null, 10091904),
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
            "and check whether the oil level has risen.",
        Bulletin("Mazda", null, 10142533),
    ),
    PlaybookVariant(
        listOf(CarMatch("Honda", setOf("CR-V"), 2007..2008)),
        codes("P0171"),
        "On 2007-2008 CR-Vs, Honda found grease from an under-hood fuse box connector can melt, run down the wiring, and drip " +
            "into the front air-fuel sensor's connector, setting P0171, often with P0134 or P0135. Check that connector.",
        Bulletin("Honda", null, 10026826),
    ),
    PlaybookVariant(
        listOf(CarMatch("Honda", setOf("Accord"), 2003..2003)),
        codes("P0171"),
        "On 2003 Accords, Honda found the hose on the intake breather pipe can let the pipe pull off the airflow chamber under " +
            "heavy throttle. On SULEV models that sets P0171. Check that the breather pipe is attached.",
        Bulletin("Honda", null, 10003060),
    ),
    PlaybookVariant(
        listOf(CarMatch("Honda", setOf("Accord", "Element"), 2003..2003)),
        codes("P0420"),
        "For 2003 Accords and Elements, Honda issued an engine computer software update for P0420. Ask a Honda dealer whether " +
            "the car has it before buying a converter.",
        Bulletin("Honda", null, 10014141),
    ),
    PlaybookVariant(
        listOf(CarMatch("Jeep", setOf("Cherokee"), 1996..1996)),
        codes("P0420"),
        "Chrysler once extended the converter warranty on some 1996 Cherokees for P0420, a failed smog test, or a rattle from " +
            "under the car, so the original converter is a known weak point. That warranty has long ended.",
        Bulletin("Chrysler", null, 10018993),
    ),
)
