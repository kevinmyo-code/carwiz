package app.otto.garage.playbook

import app.otto.model.RepairKind

private const val NO_LIVE_TEST =
    "Generic OBD gives no live value for the cam timing, so the app has no live test for this code. A shop can command the " +
        "timing solenoid on and off and watch the cam timing move."

private const val OIL_FIRST =
    "Check the oil level first. If it is low, dirty or overdue, change the oil and filter with the grade the owner's manual " +
        "names, since oil pressure moves the cam timing, then clear the code and drive."

private val VALVE_TIMING_COST = CostRange(lowUsd = 30, highUsd = 1_950)

internal val CAM_TIMING_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P0010", "P0013"),
        causes = listOf(
            Cause("a failed variable valve timing solenoid, also called the oil control valve", RepairKind.ValveTiming),
            Cause("a damaged wire, or a loose or corroded connector, at the solenoid", RepairKind.Wiring),
            Cause("sludge or dirty oil blocking the solenoid's screen, often from overdue oil changes", RepairKind.EngineOil, RepairKind.ValveTiming),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "Look at the solenoid's connector and wiring, and check that the oil is full and clean. A shop measures the " +
            "solenoid's resistance against the maker's figure and replaces it if it is out of range. $NO_LIVE_TEST",
        cost = CostRange(lowUsd = 100, highUsd = 500),
    ),
    CodePlaybook(
        codes = codes("P0011", "P0012", "P0014", "P0015"),
        causes = listOf(
            Cause("a variable valve timing solenoid, also called the oil control valve, that sticks or has a clogged screen", RepairKind.ValveTiming),
            Cause("low or dirty engine oil, or oil thicker than the maker calls for", RepairKind.EngineOil),
            Cause("a cam phaser stuck or worn", RepairKind.ValveTiming),
            Cause("a stretched timing chain or a weak chain tensioner", RepairKind.TimingChain),
            Cause("rarely, a camshaft or crankshaft sensor, its wiring, or the engine computer", RepairKind.CamSensor, RepairKind.CrankSensor, RepairKind.Wiring, RepairKind.Computer),
        ),
        test = null,
        fix = "$OIL_FIRST If the code returns, a shop checks the solenoid and its screen, then the phaser and the timing chain. " +
            "$NO_LIVE_TEST",
        cost = VALVE_TIMING_COST,
    ),
    CodePlaybook(
        codes = codes("P0016", "P0017"),
        causes = listOf(
            Cause("a stretched timing chain or belt, or one that has jumped a tooth", RepairKind.TimingChain),
            Cause("a variable valve timing solenoid or cam phaser that sticks", RepairKind.ValveTiming),
            Cause("low, dirty or wrong-grade engine oil", RepairKind.EngineOil),
            Cause("a failing crankshaft or camshaft position sensor, or its wiring", RepairKind.CrankSensor, RepairKind.CamSensor, RepairKind.Wiring),
            Cause("rarely, a toothed reluctor ring that has slipped or broken on the crankshaft or camshaft", RepairKind.EngineMechanical),
        ),
        test = null,
        fix = "$OIL_FIRST If the code returns, a shop checks the timing marks and the timing chain or belt before replacing " +
            "sensors. If the engine rattles, runs rough or has lost power, stop driving and have the car towed: a chain or belt that " +
            "jumps can let the valves hit the pistons and ruin the engine. $NO_LIVE_TEST",
        cost = VALVE_TIMING_COST,
    ),
)
