package app.otto.garage.playbook

import app.otto.model.RepairKind

private val OXYGEN_SENSOR_COST = CostRange(lowUsd = 100, highUsd = 520)
private val MAP_CIRCUIT_COST = CostRange(lowUsd = 100, highUsd = 300)
private val RELAY_CIRCUIT_COST = CostRange(lowUsd = 20, highUsd = 250)
private val CRANK_OR_CAM_COST = CostRange(lowUsd = 100, highUsd = 450)
private val LEAK_PUMP_COST = CostRange(lowUsd = 20, highUsd = 400)
private val CHARGING_COST = CostRange(lowUsd = 20, highUsd = 700)

private const val LEAK_PUMP_IS_EMISSIONS_ONLY =
    "The leak detection pump only tests the fuel vapor system for leaks, so the car is safe to drive with this code, but it " +
        "keeps the check engine light on and fails an emissions inspection."

private fun slowOxygenSensor(code: String, bank: Int, sensor: Int) = CodePlaybook(
    codes = codes(code),
    causes = listOf(
        Cause("an aged or contaminated oxygen sensor", if (sensor == 1) RepairKind.FrontOxygenSensor else RepairKind.RearOxygenSensor),
        Cause("an exhaust leak near the sensor", RepairKind.ExhaustLeak),
        Cause("a damaged connector or an open ground wire at the sensor", RepairKind.Wiring),
        Cause("an engine that burns oil or coolant, which coats the sensor", RepairKind.EngineMechanical),
    ),
    test = OxygenSensorCheck(bank, sensor),
    fix = "The engine computer saw this sensor switch too few times while it tested the converter. Listen for an exhaust leak " +
        "and look at the sensor's connector first. Ask if the engine uses oil or coolant, since that ruins a new sensor too. " +
        "Then replace the sensor. The code does not say that the converter is bad.",
    cost = OXYGEN_SENSOR_COST,
)

internal val CHRYSLER_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P1281"),
        causes = listOf(
            Cause("a thermostat stuck open", RepairKind.Thermostat),
            Cause("a coolant temperature sensor that reads low, or high resistance in its wiring", RepairKind.CoolantTempSensor, RepairKind.Wiring),
            Cause("low coolant or the wrong coolant mix", RepairKind.CoolingSystem),
        ),
        test = Thermostat,
        fix = "The engine computer sets this when the coolant stays below about 80 °C (176 °F) on a drive. How long it waits depends " +
            "on the load and on how cold the engine started, and very cold weather alone can set it. Check the coolant level with " +
            "the engine cold. If the engine stays cold on a drive, test the coolant temperature sensor and its wiring first, since a " +
            "sensor that reads low sets the same code, then replace the thermostat.",
        cost = CostRange(lowUsd = 80, highUsd = 310),
    ),
    CodePlaybook(
        codes = codes("P1282"),
        causes = listOf(
            Cause("an open or short to ground in the wire from the engine computer to the fuel pump relay", RepairKind.Wiring),
            Cause("an open in the relay's power feed, such as a blown fuse", RepairKind.Wiring),
            Cause("a failed fuel pump relay", RepairKind.FuelPumpRelay),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "With the relay pulled and the key on, check for 12 volts at the relay socket. If it is missing, trace the fused " +
            "feed. If it is there, check the control wire from the engine computer to the relay for an open or a short to " +
            "ground. Swap in a known good relay of the same type to rule the relay out.",
        cost = CostRange(lowUsd = 20, highUsd = 250),
    ),
    slowOxygenSensor("P1195", bank = 1, sensor = 1),
    slowOxygenSensor("P1196", bank = 2, sensor = 1),
    slowOxygenSensor("P1197", bank = 1, sensor = 2),
    CodePlaybook(
        codes = codes("P1294", "P1299"),
        causes = listOf(
            Cause("a vacuum leak at the intake, a vacuum hose or the brake booster", RepairKind.VacuumLeak),
            Cause("carbon in the throttle body or a sticking idle air control valve", RepairKind.ThrottleBody, RepairKind.IdleAirControl),
            Cause("a throttle plate or cable that does not close all the way", RepairKind.ThrottleBody),
            Cause("damaged wiring to the idle air control valve", RepairKind.Wiring),
        ),
        test = IdleSpeed,
        fix = "P1294 means the idle stayed too far above or below its target. P1299 means the idle air valve was fully shut and " +
            "the engine still got too much air, so go straight to a vacuum leak. Check the hoses and the brake booster line, " +
            "see that the throttle returns to its stop, then clean the throttle body and the idle air valve.",
        cost = CostRange(lowUsd = 20, highUsd = 710),
    ),
    CodePlaybook(
        codes = codes("P1296"),
        causes = listOf(
            Cause("an open or a short to ground in the MAP sensor's 5 volt supply or its signal wire", RepairKind.Wiring),
            Cause("a loose or corroded MAP sensor connector", RepairKind.Wiring),
            Cause("a failed MAP sensor", RepairKind.MapSensor),
            Cause("less often, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "With the key on, measure the supply wire at the MAP sensor's connector. If the 5 volts is missing, unplug the other " +
            "sensors on that supply one at a time, since one that is shorted pulls it down for all of them, then trace the " +
            "wire. If the 5 volts is there, suspect the sensor.",
        cost = MAP_CIRCUIT_COST,
    ),
    CodePlaybook(
        codes = codes("P1297"),
        causes = listOf(
            Cause("a blocked, split or loose vacuum passage or hose to the MAP sensor", RepairKind.VacuumLeak),
            Cause("a failed MAP sensor", RepairKind.MapSensor),
            Cause("an open 5 volt supply or an intermittent connector at the sensor", RepairKind.Wiring),
        ),
        test = null,
        fix = "The MAP sensor read the same pressure with the engine stopped and running. Check that its vacuum port or hose is " +
            "clear and tight, then its connector, then replace the sensor.",
        cost = MAP_CIRCUIT_COST,
    ),
    CodePlaybook(
        codes = codes("P1388"),
        causes = listOf(
            Cause("a failed auto shutdown (ASD) relay", RepairKind.Other),
            Cause("an open or a short in the relay's control wire", RepairKind.Wiring),
            Cause("a blown fuse or an open in the ignition feed to the relay coil", RepairKind.Wiring),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The auto shutdown relay feeds the coils and the injectors, so the engine may stall or not start. Swap in a known " +
            "good relay of the same type, check the ignition fuses, then trace the control wire to the engine computer.",
        cost = RELAY_CIRCUIT_COST,
    ),
    CodePlaybook(
        codes = codes("P1389"),
        causes = listOf(
            Cause("a blown fuse or an open in the relay's battery feed", RepairKind.Wiring),
            Cause("a failed auto shutdown (ASD) relay", RepairKind.Other),
            Cause("an open or chafed wire on the relay's output", RepairKind.Wiring),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The auto shutdown relay was switched on, but its power never reached the engine computer. Swap in a known good relay " +
            "of the same type and check its battery fuse. If the engine runs, the relay works and the output wire back to the " +
            "engine computer is open.",
        cost = RELAY_CIRCUIT_COST,
    ),
    CodePlaybook(
        codes = codes("P1391"),
        causes = listOf(
            Cause("a failing crankshaft position sensor", RepairKind.CrankSensor),
            Cause("a failing camshaft position sensor", RepairKind.CamSensor),
            Cause("a loose, corroded or heat damaged connector or wire at either sensor", RepairKind.Wiring),
            Cause("on an engine with a distributor, a loose rotor or a worn drive", RepairKind.EngineMechanical),
            Cause("a damaged flywheel or flexplate", RepairKind.EngineMechanical),
        ),
        test = null,
        fix = "The signal from the crank or the cam sensor dropped out and came back, which can stall the engine without warning. " +
            "Wiggle both connectors and their wires with the engine idling. A stumble finds the fault. If the engine stalls hot " +
            "and restarts once cool, suspect the crank sensor first.",
        cost = CRANK_OR_CAM_COST,
    ),
    CodePlaybook(
        codes = codes("P1398"),
        causes = listOf(
            Cause("a failing crankshaft position sensor, or one not seated properly", RepairKind.CrankSensor),
            Cause("a damaged crank sensor connector", RepairKind.Wiring),
            Cause("a bent or cracked flexplate", RepairKind.EngineMechanical),
        ),
        test = null,
        fix = "The engine computer could not learn a steady crank signal, and it needs one to count misfires. It learns while the car " +
            "coasts down from speed with your foot off the gas. Check the crank sensor's bolts and its connector, then replace " +
            "the sensor. Ask if the sensor, the flexplate or the transmission was changed just before the code.",
        cost = CRANK_OR_CAM_COST,
    ),
    CodePlaybook(
        codes = codes("P1489", "P1490", "P1491"),
        causes = listOf(
            Cause("a failed radiator fan relay", RepairKind.CoolingSystem),
            Cause("a blown fuse or an open in the relay's ignition feed", RepairKind.Wiring),
            Cause("an open or a short in the relay's control wire", RepairKind.Wiring),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The electric radiator fan may not run, so watch the temperature gauge, and stop if it climbs. Turn the air " +
            "conditioning on and see if the fan starts. Swap in a known good relay of the same type and check the fuse, then " +
            "trace the control wire.",
        cost = RELAY_CIRCUIT_COST,
    ),
    CodePlaybook(
        codes = codes("P1486"),
        causes = listOf(
            Cause("a pinched or kinked hose between the fuel tank, the charcoal canister and the purge valve", RepairKind.EvapLeak),
            Cause("a blocked leak detection pump or its hose", RepairKind.EvapLeak),
            Cause("a blocked charcoal canister", RepairKind.EvapLeak),
        ),
        test = null,
        fix = "Follow the vapor hoses from the tank to the canister and on to the engine, and straighten or replace any that is " +
            "pinched, often after other work under the car. Then blow through the hoses and the canister to find a blockage. " +
            LEAK_PUMP_IS_EMISSIONS_ONLY,
        cost = LEAK_PUMP_COST,
    ),
    CodePlaybook(
        codes = codes("P1494"),
        causes = listOf(
            Cause("a cracked, loose or missing vacuum hose to the leak detection pump", RepairKind.VacuumLeak),
            Cause("a failed leak detection pump", RepairKind.EvapLeak),
            Cause("damaged wiring to the pump, or a blown fuse", RepairKind.Wiring),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The pump runs on engine vacuum. Check its vacuum hose end to end first, since that is the cheap fault, then its " +
            "connector and fuse, then replace the pump. $LEAK_PUMP_IS_EMISSIONS_ONLY",
        cost = LEAK_PUMP_COST,
    ),
    CodePlaybook(
        codes = codes("P1495"),
        causes = listOf(
            Cause("a blown fuse that feeds the pump", RepairKind.Wiring),
            Cause("damaged wiring or a loose connector at the pump", RepairKind.Wiring),
            Cause("a failed leak detection pump", RepairKind.EvapLeak),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "Check the fuse that feeds the pump first. If oxygen sensor heater codes came with this one, they may share that fuse. " +
            "Then check the pump's connector and wiring, then replace the pump. $LEAK_PUMP_IS_EMISSIONS_ONLY",
        cost = LEAK_PUMP_COST,
    ),
    CodePlaybook(
        codes = codes("P1492", "P1493"),
        causes = listOf(
            Cause("a failed battery or ambient temperature sensor", RepairKind.Other),
            Cause("an open or a short in the sensor's wiring", RepairKind.Wiring),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The engine computer uses this reading to set the charging voltage, so check that the battery charges normally. Look at " +
            "the sensor's connector and wiring, then replace the sensor.",
        cost = CostRange(lowUsd = 20, highUsd = 200),
    ),
    CodePlaybook(
        codes = codes("P1682"),
        causes = listOf(
            Cause("a loose belt, or a worn alternator", RepairKind.Other),
            Cause("a corroded or loose cable at the battery, the alternator or the engine ground", RepairKind.Wiring),
            Cause("an open or a short in the alternator's field wires", RepairKind.Wiring),
            Cause("a battery temperature sensor that reads wrong", RepairKind.Other),
            Cause("less often, the engine computer, which regulates the voltage", RepairKind.Computer),
        ),
        test = null,
        fix = "The battery is not being charged, so the car will stop once it is flat. Look at the belt, clean and tighten the " +
            "battery, alternator and ground cables, and have a parts store test the alternator. The regulator is inside the " +
            "engine computer, so check the field wires before you blame a new alternator.",
        cost = CHARGING_COST,
    ),
    CodePlaybook(
        codes = codes("P1594"),
        causes = listOf(
            Cause("a short to ground in the alternator's field wire", RepairKind.Wiring),
            Cause("a shorted alternator", RepairKind.Other),
            Cause("a battery temperature sensor that reads wrong", RepairKind.Other),
            Cause("less often, the engine computer, which regulates the voltage", RepairKind.Computer),
        ),
        test = null,
        fix = "The battery is being overcharged, which can boil it and harm electronics, so keep drives short until it is fixed. " +
            "Check the field wire for a short to ground, then have the alternator tested. The regulator is inside the engine " +
            "computer.",
        cost = CHARGING_COST,
    ),
    CodePlaybook(
        codes = codes("P1899"),
        causes = listOf(
            Cause("a worn or dirty park/neutral switch", RepairKind.TransmissionInternal),
            Cause("damaged wiring at the switch, on the side of the transmission", RepairKind.Wiring),
            Cause("less often, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "Set the parking brake, hold the foot brake, and see if the engine cranks only in Park and Neutral, and if the reverse " +
            "lights work. If not, check the switch's connector and wiring, then clean or replace the switch.",
        cost = CostRange(lowUsd = 20, highUsd = 350),
    ),
    CodePlaybook(
        codes = codes("P1744", "P1745", "P1746", "P1747", "P1748", "P1749"),
        causes = listOf(
            Cause("damaged wiring or a loose connector between the transmission and its computer", RepairKind.Wiring),
            Cause("a failed solenoid inside the transmission", RepairKind.TransmissionSolenoid),
            Cause("a poor ground at the transmission case", RepairKind.Wiring),
            Cause("less often, the transmission computer", RepairKind.Computer),
        ),
        test = null,
        fix = "On a Jeep with the Aisin AW4 automatic, this is an electrical fault in one solenoid, not a worn transmission. P1744 and " +
            "P1745 are solenoid A, P1746 and P1747 are solenoid B, and P1748 and P1749 are the lockup solenoid. Clean the " +
            "transmission's connector and check its wires, then have a shop measure that solenoid. The solenoids come out " +
            "through the oil pan. If the vehicle has another automatic, have a shop confirm what the code means there.",
        cost = CostRange(lowUsd = 50, highUsd = 1_000),
    ),
    CodePlaybook(
        codes = codes("P1718", "P1742", "P1743"),
        causes = listOf(
            Cause("a failed transmission computer", RepairKind.Computer),
            Cause("a poor power feed or ground at the transmission computer", RepairKind.Wiring),
        ),
        test = null,
        fix = "On a Jeep with the Aisin AW4 automatic, the transmission computer found a fault inside itself, and the factory answer " +
            "is to replace it. First clean its connector, power feed and ground, clear the code, and see if it comes back. If " +
            "the vehicle has another automatic, have a shop confirm what the code means there.",
        cost = CostRange(lowUsd = 50, highUsd = 600),
    ),
)
