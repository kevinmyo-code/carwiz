package app.otto.garage.playbook

import app.otto.model.RepairKind

private const val FUEL_IS_CUT =
    "The engine computer may also shut off fuel to a cylinder that misfires this much, to protect the catalytic converter, so " +
        "the engine can feel worse than the first fault alone."

private fun CodePlaybook.withFuelCutNote(): CodePlaybook = copy(fix = "$fix $FUEL_IS_CUT")

internal val BMW_ENGINE_PLAYBOOKS = listOf(
    FUEL_TRIM_PLAYBOOKS.playbookFor("P0171").copy(codes = codes("P1083", "P1085")),
    FUEL_TRIM_PLAYBOOKS.playbookFor("P0172").copy(codes = codes("P1084", "P1086")),
    CodePlaybook(
        codes = codes("P1174", "P1175", "P1188", "P1189"),
        causes = listOf(
            Cause("a vacuum leak: a cracked intake boot, crankcase vent hose, or intake gasket", RepairKind.VacuumLeak),
            Cause("a dirty or failing mass airflow (MAF) sensor", RepairKind.MafSensor),
            Cause("fuel pressure that is too low or too high", RepairKind.FuelPressure),
            Cause("a worn front oxygen sensor", RepairKind.FrontOxygenSensor),
            Cause("a clogged or leaking fuel injector", RepairKind.FuelInjector),
        ),
        test = FuelTrims,
        fix = "The fuel correction on one bank of cylinders went out of range. The code does not say if the engine runs lean or rich, " +
            "so run the fuel trim test first. If it runs lean, look for a vacuum leak: flex the rubber intake boot, since cracks " +
            "hide in its folds, and check the crankcase vent hoses. If it runs rich, check the fuel pressure and the injectors.",
        cost = CostRange(lowUsd = 20, highUsd = 900),
    ),
    MISFIRE_PLAYBOOKS.playbookFor("P0300").copy(codes = codes("P1340")),
    MISFIRE_PLAYBOOKS.playbookFor("P0300").copy(codes = codes("P1341")).withFuelCutNote(),
    MISFIRE_PLAYBOOKS.playbookFor("P0301").copy(codes = codes("P1342", "P1344", "P1346", "P1348", "P1350", "P1352", "P1354", "P1356", "P1358")),
    MISFIRE_PLAYBOOKS.playbookFor("P0301")
        .copy(codes = codes("P1343", "P1345", "P1347", "P1349", "P1351", "P1353", "P1355", "P1357", "P1359"))
        .withFuelCutNote(),
    POSITION_SENSOR_PLAYBOOKS.playbookFor("P0336").copy(codes = codes("P1396")),
    POSITION_SENSOR_PLAYBOOKS.playbookFor("P0341").copy(codes = codes("P1313", "P1317")),
    CodePlaybook(
        codes = codes("P1397"),
        causes = listOf(
            Cause("a failed exhaust camshaft sensor", RepairKind.CamSensor),
            Cause("a damaged wire, or a loose, oily, or corroded connector, at the sensor", RepairKind.Wiring),
            Cause("worn seals inside the VANOS unit, which moves the camshafts", RepairKind.ValveTiming),
        ),
        test = null,
        fix = "The engine still runs with this fault, but with less pull, because the engine computer stops moving the camshafts. " +
            "With the ignition off, unplug the exhaust camshaft sensor and look for oil or damage in the connector. Replace the sensor with a genuine BMW " +
            "one first, because it is the smaller job. If the code returns, have a shop check the VANOS unit.",
        cost = CostRange(lowUsd = 100, highUsd = 1_950),
    ),
    CodePlaybook(
        codes = codes("P1500", "P1501", "P1510"),
        causes = listOf(
            Cause("dirt in the idle control valve that makes it stick", RepairKind.IdleAirControl),
            Cause("a vacuum leak at the valve's hoses, clamps, or gasket, or at the intake boot", RepairKind.VacuumLeak),
            Cause("a failed idle control valve", RepairKind.IdleAirControl),
            Cause("a broken wire, or a loose or corroded connector, at the valve", RepairKind.Wiring),
        ),
        test = IdleSpeed,
        fix = "Take the idle control valve out and look for dirt in the valve and its air passages. Clean it, and check that it moves " +
            "freely. Check its gasket, its mounting, and its hose clamps, since air that leaks in there also upsets the idle. " +
            "Replace the valve if it still sticks.",
        cost = CostRange(lowUsd = 20, highUsd = 630),
    ),
    CodePlaybook(
        codes = codes("P1502", "P1503", "P1504", "P1505", "P1506", "P1507", "P1508", "P1509", "P1550"),
        causes = listOf(
            Cause("a broken wire, or a loose or corroded connector, at the idle control valve", RepairKind.Wiring),
            Cause("a failed winding inside the idle control valve", RepairKind.IdleAirControl),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The engine computer found an open or a short in the circuit of the idle control valve. Check the valve's connector and " +
            "wires before you buy a valve. One owner fitted a new valve and the code came back, so do not rule out the wiring. A shop " +
            "measures the resistance of the valve's windings and replaces the valve if one is open or shorted.",
        cost = CostRange(lowUsd = 20, highUsd = 630),
    ),
    CodePlaybook(
        codes = codes("P1511", "P1512", "P1513", "P1593"),
        causes = listOf(
            Cause("a failed DISA unit, the flap valve on the side of the intake manifold", RepairKind.AirIntake),
            Cause("a broken wire, or a loose or corroded connector, at the DISA unit", RepairKind.Wiring),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The engine computer found an open or a short in the circuit of the DISA unit, a flap that changes the length of the " +
            "intake path. With the engine off, check its connector, then take the unit out. The flap should move and spring back, and " +
            "its pin should not be loose. If the flap rattles or the pin is loose, do not drive the car until it is replaced, because " +
            "the engine can swallow the parts. Check its rubber seal too, since a flat one leaks air and sets lean codes.",
        cost = CostRange(lowUsd = 20, highUsd = 500),
    ),
    CodePlaybook(
        codes = codes("P1519", "P1520", "P1522", "P1523"),
        causes = listOf(
            Cause("low or dirty engine oil", RepairKind.EngineOil),
            Cause("worn seals inside the VANOS unit, which moves the camshafts with oil pressure", RepairKind.ValveTiming),
            Cause("a VANOS solenoid that sticks", RepairKind.ValveTiming),
            Cause("a camshaft sensor that gives a wrong reading", RepairKind.CamSensor),
            Cause("camshaft timing that is off, for example after recent engine work", RepairKind.TimingChain),
        ),
        test = null,
        fix = "The camshaft did not reach the position that the engine computer asked for. VANOS works on oil pressure, so check the " +
            "oil level and the last oil change first. Then a shop tests the VANOS solenoids and the camshaft sensors with a BMW " +
            "scanner before it opens the VANOS unit. If the code came right after engine work, have the camshaft timing checked.",
        cost = CostRange(lowUsd = 30, highUsd = 1_950),
    ),
    CodePlaybook(
        codes = codes("P1525", "P1526", "P1527", "P1528", "P1529", "P1530", "P1531", "P1532", "P1533", "P1534"),
        causes = listOf(
            Cause("a loose, oily, or corroded connector at the VANOS solenoid", RepairKind.Wiring),
            Cause("a failed VANOS solenoid", RepairKind.ValveTiming),
            Cause("a broken or chafed wire to the solenoid", RepairKind.Wiring),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The engine computer found an open or a short in the circuit of a VANOS solenoid, which moves a camshaft. With the engine " +
            "off and cold, unplug the solenoid, clean both halves of the connector with electronic contact cleaner, let them " +
            "dry, plug it back in, and clear the code. If the code returns, a shop checks the wire and replaces the solenoid.",
        cost = CostRange(lowUsd = 20, highUsd = 500),
    ),
    CodePlaybook(
        codes = codes("P1619", "P1620", "P1622"),
        causes = listOf(
            Cause("a failed heater inside the thermostat, which is replaced as one part", RepairKind.Thermostat),
            Cause("a broken wire, or a loose or corroded connector, at the thermostat", RepairKind.Wiring),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "This code is about the thermostat, not the MAP sensor. The engine computer heats the thermostat to open it early when " +
            "the engine works hard, and it found an open or a short in that heater circuit. The thermostat can still open on its own " +
            "when the coolant gets hot. Check the connector on the thermostat housing, then replace the thermostat with the engine " +
            "cold and bleed the cooling system. If the temperature gauge climbs past the middle, stop driving.",
        cost = CostRange(lowUsd = 150, highUsd = 750),
    ),
)
