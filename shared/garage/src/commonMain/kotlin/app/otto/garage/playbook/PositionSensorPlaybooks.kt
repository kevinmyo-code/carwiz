package app.otto.garage.playbook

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
            "a failed crankshaft position sensor",
            "a damaged wire, or a loose or corroded connector, at the sensor",
            "a damaged reluctor ring, the toothed wheel the sensor reads, or a damaged harmonic balancer",
            "a broken timing belt or chain",
            "rarely, the engine computer",
        ),
        test = null,
        fix = "$MAY_NOT_START Look at the sensor's connector and wiring first. A shop checks the sensor's signal while the engine " +
            "cranks, and checks the reluctor ring and the timing belt or chain, before replacing the sensor. $NO_LIVE_TEST",
        cost = CRANK_SENSOR_COST,
    ),
    CodePlaybook(
        codes = codes("P0336"),
        causes = listOf(
            "a failed crankshaft position sensor, or metal shavings stuck on its tip",
            "a worn, broken or loose reluctor ring, the toothed wheel the sensor reads",
            "a damaged wire, or a loose or corroded connector",
            "a failing camshaft position sensor, or engine misfires",
            "rarely, the engine computer",
        ),
        test = null,
        fix = "$MAY_NOT_START Look at the connector and wiring. A shop cleans the sensor's tip, checks its gap to the reluctor ring " +
            "and the ring's teeth, and rules out misfires and the camshaft sensor before replacing the crankshaft sensor. $NO_LIVE_TEST",
        cost = CRANK_SENSOR_COST,
    ),
    CodePlaybook(
        codes = codes("P0340", "P0342", "P0343", "P0344"),
        causes = listOf(
            "a failed camshaft position sensor",
            "a damaged wire, or a loose or corroded connector, at the sensor",
            "a failing crankshaft position sensor",
            "a timing belt or chain problem",
            "rarely, the engine computer",
        ),
        test = null,
        fix = "$MAY_NOT_START Look at the sensor's connector and wiring first, since they are often skipped. A shop checks the " +
            "sensor's supply, ground and signal before replacing it. $NO_LIVE_TEST",
        cost = CAM_SENSOR_COST,
    ),
    CodePlaybook(
        codes = codes("P0341"),
        causes = listOf(
            "a failed or badly fitted camshaft position sensor",
            "a damaged wire, or a loose or corroded connector",
            "a timing belt or chain that has stretched or jumped a tooth",
            "a damaged reluctor wheel on the camshaft, or debris on the sensor",
            "a variable valve timing fault",
            "electrical noise from the ignition, such as a failing coil or plug wire",
        ),
        test = null,
        fix = "$MAY_NOT_START Look at the connector and wiring. Long cranking on a weak battery can also set this code, so test " +
            "the battery if the car was slow to start. A shop compares the camshaft and crankshaft signals and checks the timing " +
            "before replacing the sensor. A stretched timing chain or belt costs far more to fix. $NO_LIVE_TEST",
        cost = CAM_SENSOR_COST,
    ),
)
