package app.otto.garage.playbook

private val CARS_WITH_BMWS_FIRST_TANK_LEAK_TEST = listOf(
    E36_328_UNTIL_1998,
    CarMatch("BMW", setOf("318i", "318iS", "318iC"), 1997..1998),
    CarMatch("BMW", setOf("Z3"), 1997..1998, liters = 1.9),
) + E36_M3.madeIn(1996..1998) + z3(1997..1998, 2.8)

internal val BMW_E36_BULLETIN_VARIANTS = listOf(
    PlaybookVariant(
        CARS_WITH_BMWS_FIRST_TANK_LEAK_TEST,
        codes("P0442", "P0455"),
        "On these cars, BMW says to check the gas cap before anything else. If you can pull the cap off without turning it, it was not closed, and that " +
            "alone set the code. Turn it to the full stop, and make sure that its strap is not caught under it. If the code returns, look at " +
            "the cap's seal, at the hose fittings by the fuel system's small expansion tank, which can break, and at the hose to the tank " +
            "pressure sensor, which can be pinched. Check that the O-ring on the purge valve hose and the shut-off valve in the charcoal canister " +
            "sit right, and that the purge valve holds a vacuum.",
        Bulletin("BMW", "SI 16 05 97", null),
    ),
    PlaybookVariant(
        CARS_WITH_BMWS_FIRST_TANK_LEAK_TEST,
        codes("P0446"),
        "On these cars, this code points to the charcoal canister's shut-off valve. BMW calls the fault jammed shut, and names two things that you " +
            "can check without its scan tool. The hose to the fuel tank pressure sensor may be pinched. If it is, move it or shorten it. Or " +
            "something may block the valve, so that it cannot move all the way. Take the valve out of the canister and look for anything stuck " +
            "in it. Do both before you buy a valve.",
        Bulletin("BMW", "SI 16 05 97", null),
    ),
)
