package app.otto.garage.playbook

import app.otto.model.RepairKind

private const val NO_LIVE_TEST =
    "Generic OBD gives no live value for this sensor's signal, and an engine that will not start sends no live data, so the " +
        "app has no live test for this code."

private const val MAY_NOT_START =
    "This code can make the engine hard to start, stall, or not start at all. If it stalls or runs rough, do not drive it " +
        "until it is fixed."

private val CRANK_SENSOR_COST = CostRange(lowUsd = 100, highUsd = 400)
private val CAM_SENSOR_COST = CostRange(lowUsd = 100, highUsd = 450)

internal val POSITION_SENSOR_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P0335", "P0337", "P0338", "P0339"),
        causes = listOf(
            Cause("a failed crankshaft position sensor", RepairKind.CrankSensor),
            Cause("a damaged wire, or a loose or corroded connector, at the sensor", RepairKind.Wiring),
            Cause("a damaged reluctor ring, the toothed wheel the sensor reads, or a damaged harmonic balancer", RepairKind.EngineMechanical),
            Cause("a broken timing belt or chain", RepairKind.TimingChain),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "$MAY_NOT_START Look at the sensor's connector and wiring first. A shop checks the sensor's signal while the engine " +
            "cranks, and checks the reluctor ring and the timing belt or chain, before replacing the sensor. $NO_LIVE_TEST",
        cost = CRANK_SENSOR_COST,
    ),
    CodePlaybook(
        codes = codes("P0336"),
        causes = listOf(
            Cause("a failed crankshaft position sensor, or metal shavings stuck on its tip", RepairKind.CrankSensor),
            Cause("a worn, broken or loose reluctor ring, the toothed wheel the sensor reads", RepairKind.EngineMechanical),
            Cause("a damaged wire, or a loose or corroded connector", RepairKind.Wiring),
            Cause("a failing camshaft position sensor, or engine misfires", RepairKind.CamSensor, RepairKind.SparkPlugs, RepairKind.IgnitionCoil),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "$MAY_NOT_START Look at the connector and wiring. A shop cleans the sensor's tip, checks its gap to the reluctor ring " +
            "and the ring's teeth, and rules out misfires and the camshaft sensor before replacing the crankshaft sensor. $NO_LIVE_TEST",
        cost = CRANK_SENSOR_COST,
    ),
    CodePlaybook(
        codes = codes("P0340", "P0342", "P0343", "P0344"),
        causes = listOf(
            Cause("a failed camshaft position sensor", RepairKind.CamSensor),
            Cause("a damaged wire, or a loose or corroded connector, at the sensor", RepairKind.Wiring),
            Cause("a failing crankshaft position sensor", RepairKind.CrankSensor),
            Cause("a timing belt or chain problem", RepairKind.TimingChain),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "$MAY_NOT_START Look at the sensor's connector and wiring first, since they are often skipped. A shop checks the " +
            "sensor's supply, ground and signal before replacing it. $NO_LIVE_TEST",
        cost = CAM_SENSOR_COST,
    ),
    CodePlaybook(
        codes = codes("P0341"),
        causes = listOf(
            Cause("a failed or badly fitted camshaft position sensor", RepairKind.CamSensor),
            Cause("a damaged wire, or a loose or corroded connector", RepairKind.Wiring),
            Cause("a timing belt or chain that has stretched or jumped a tooth", RepairKind.TimingChain),
            Cause("a damaged reluctor wheel on the camshaft, or debris on the sensor", RepairKind.EngineMechanical),
            Cause("a variable valve timing fault", RepairKind.ValveTiming),
            Cause("electrical noise from the ignition, such as a failing coil or plug wire", RepairKind.IgnitionCoil, RepairKind.SparkPlugs),
        ),
        test = null,
        fix = "$MAY_NOT_START Look at the connector and wiring. Long cranking on a weak battery can also set this code, so test " +
            "the battery if the car was slow to start. A shop compares the camshaft and crankshaft signals and checks the timing " +
            "before replacing the sensor. A stretched timing chain or belt costs far more to fix. $NO_LIVE_TEST",
        cost = CAM_SENSOR_COST,
    ),
)
