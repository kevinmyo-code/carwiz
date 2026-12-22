package app.otto.garage.playbook

internal val BMW_BULLETIN_VARIANTS = listOf(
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
        VANOS_GEAR_BOLTS.cars,
        codes("P0011", "P0012", "P0014", "P0015", "P0016", "P0017", "P0340", "P0341"),
        "BMW recalled some sixes built from September 2009 to July 2012 because the bolts on the VANOS gears, the cam timing " +
            "adjusters, can loosen or break, so the engine can lose power, stall, or fail to restart. A dealer fits new bolts " +
            "free under NHTSA recall 14V-176 or 23V-707. Have the user check their VIN at nhtsa.gov/recalls or with a BMW dealer " +
            "before paying for anything. Signs are a rattle, lost power, and the check engine light; a BMW scanner shows cam " +
            "timing faults such as 2D5A, 2D5B, 2D60, 2D61, 2D9F, or 2DA1. If a bolt is already loose or broken, BMW replaces " +
            "that VANOS gear and removes any broken pieces, which can mean taking the oil pan off. With a rattle and these " +
            "codes, don't drive it hard, and get it seen soon.",
        VANOS_GEAR_BOLTS.source,
    ),
    PlaybookVariant(
        VANOS_SOLENOIDS.cars,
        codes("P0011", "P0012", "P0014", "P0015"),
        "On BMW sixes with the N51, N52, or N54 engine built from March 2005 to January 2010, BMW found that too " +
            "little oil pressure can reach the intake VANOS unit, a cam timing adjuster. The car loses power after a " +
            "long drive, then usually runs normally once the ignition is switched off and on. A BMW scanner shows " +
            "2A82, 2A87, 130108, or 130308. Test: take out the oil filter cap and check that its insert is there, " +
            "since it can be thrown out with the old filter. Without it, unfiltered oil can clog the VANOS solenoids, " +
            "and BMW replaces the whole cap. Fix: BMW replaces both VANOS solenoids and changes the oil and filter.",
        VANOS_SOLENOIDS.source,
    ),
)
