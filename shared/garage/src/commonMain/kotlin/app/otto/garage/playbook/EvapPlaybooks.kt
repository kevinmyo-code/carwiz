package app.otto.garage.playbook

private const val MONITOR_RUNS =
    "After a fix, the code stays off only once the EVAP monitor runs again, which needs the car to sit cold, usually overnight, " +
        "with the tank between about a quarter and three quarters full, so it can take a few days."

internal val EVAP_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P0455", "P0457"),
        causes = listOf(
            "a fuel cap that is loose, missing, or has a worn seal",
            "a cracked or disconnected EVAP hose, or a cracked filler neck",
            "an EVAP purge or vent valve stuck open",
            "a cracked charcoal canister",
            "a leaking fuel tank or tank seal",
        ),
        test = null,
        fix = "Check the fuel cap first: tighten it until it clicks, or replace a cap with a cracked seal, then clear the code. If " +
            "it comes back, ask a shop for a smoke test, which shows where the vapor escapes. $MONITOR_RUNS",
        cost = CostRange(lowUsd = 20, highUsd = 700),
    ),
    CodePlaybook(
        codes = codes("P0442", "P0456"),
        causes = listOf(
            "a fuel cap with a worn seal",
            "a small crack in an EVAP hose or fitting",
            "a purge or vent valve that does not seal",
            "a cracked charcoal canister or filler neck",
        ),
        test = null,
        fix = "Replace the fuel cap if its seal is cracked or worn, then clear the code. A leak this small rarely shows by eye, so " +
            "if it comes back, ask a shop for a smoke test. $MONITOR_RUNS",
        cost = CostRange(lowUsd = 20, highUsd = 600),
    ),
    CodePlaybook(
        codes = codes("P0440", "P0441"),
        causes = listOf(
            "an EVAP purge valve stuck open or closed",
            "a cracked, clogged or loose purge or vent hose",
            "a fuel cap that does not seal",
            "a faulty vent valve",
            "a cracked charcoal canister",
        ),
        test = null,
        fix = "Check the fuel cap and the EVAP hoses you can see, then have the purge and vent valves tested: each should hold " +
            "vacuum when closed. A shop smoke test finds a leak. $MONITOR_RUNS",
        cost = CostRange(lowUsd = 50, highUsd = 600),
    ),
    CodePlaybook(
        codes = codes("P0443", "P0444", "P0445"),
        causes = listOf(
            "a failed purge valve solenoid",
            "a broken wire, a loose or corroded connector, or a blown fuse in the purge valve circuit",
            "rarely, the engine computer",
        ),
        test = null,
        fix = "Check the purge valve's connector, its wiring and the fuse, then test the valve's power, ground and resistance. " +
            "Replace the valve if the circuit is good.",
        cost = CostRange(lowUsd = 50, highUsd = 400),
    ),
    CodePlaybook(
        codes = codes("P0446", "P0447", "P0448", "P0449"),
        causes = listOf(
            "an EVAP vent valve that is stuck, or blocked by dirt or debris",
            "a broken wire or a loose connector in the vent valve circuit",
            "a fuel cap that does not seal",
            "a clogged or cracked charcoal canister or vent hose",
        ),
        test = null,
        fix = "Inspect the vent valve, usually near the charcoal canister by the fuel tank, with its hose and connector. Clear a " +
            "blocked vent line, then test the valve, and replace it if it does not open and close. $MONITOR_RUNS",
        cost = CostRange(lowUsd = 100, highUsd = 600),
    ),
    CodePlaybook(
        codes = codes("P0450", "P0451", "P0452", "P0453"),
        causes = listOf(
            "a faulty fuel tank pressure sensor",
            "a broken wire or a loose connector at the sensor",
            "a faulty fuel level sender or a damaged tank seal",
            "a clogged charcoal canister or vent valve",
        ),
        test = null,
        fix = "Check the tank pressure sensor's wiring and connector, usually on top of the fuel tank, then test the sensor. The " +
            "fuel cap, purge valve and vent valve are often blamed by mistake for this code, so test before replacing them.",
        cost = CostRange(lowUsd = 100, highUsd = 400),
    ),
)
