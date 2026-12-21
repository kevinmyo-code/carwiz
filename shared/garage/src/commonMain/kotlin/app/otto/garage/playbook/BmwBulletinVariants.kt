package app.otto.garage.playbook

import app.otto.model.Fuel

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
        listOf(
            CarMatch("BMW", setOf("128i"), 2010..2011),
            CarMatch("BMW", setOf("135i"), 2011..2011),
            CarMatch("BMW", E9X_328, 2010..2012, liters = 3.0),
            CarMatch("BMW", setOf("335i", "335xi", "335i xDrive"), 2011..2012),
            CarMatch("BMW", setOf("528i", "535i", "535i xDrive"), 2011..2011),
            CarMatch("BMW", setOf("X3"), 2011..2011, liters = 3.0),
            CarMatch("BMW", setOf("X5"), 2010..2010, liters = 3.0, fuel = Fuel.Gasoline),
        ),
        codes("P0011", "P0012", "P0014", "P0015", "P0016", "P0017", "P0340", "P0341"),
        "On some BMW sixes built from September 2009 to August 2011, to October 2011 for the X3, to April 2012 for the 3 " +
            "Series, and from October 2009 to March 2010 for the X5, BMW found the bolts on the VANOS gears, the cam timing " +
            "adjusters, can loosen or break. Signs are a rattle, lost power, and the check engine light; a BMW scanner shows " +
            "cam timing faults such as 2D5A, 2D5B, 2D60, 2D61, 2D9F, or 2DA1. BMW replaces the damaged VANOS gear, fits new " +
            "bolts to the other one, and removes any broken bolt pieces, which can mean taking the oil pan off. Ask a BMW " +
            "dealer to check for an open campaign first. With a rattle and these codes, don't drive it hard, and get it seen soon.",
        BmwBulletin.VanosGearBolts.source,
    ),
)
