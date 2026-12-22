package app.otto.garage.playbook

import app.otto.model.RepairKind

private const val VAPOR_FAULT_IS_SAFE_TO_DRIVE =
    "A fuel vapor fault does not hurt how the car drives, but a strong fuel smell needs fixing before the car is parked indoors."

private val VAPOR_VALVE_COST = CostRange(lowUsd = 50, highUsd = 400)
private val EGR_COST = CostRange(lowUsd = 50, highUsd = 600)
private val GEARBOX_SWITCH_COST = CostRange(lowUsd = 20, highUsd = 350)

internal val NISSAN_PLAYBOOKS: List<CodePlaybook> = listOf(
    CodePlaybook(
        codes = codes("P1320"),
        causes = listOf(
            Cause("a failing ignition coil or its power transistor, built into the distributor on older engines", RepairKind.IgnitionCoil),
            Cause("damaged wiring or a loose connector at the coil or the distributor", RepairKind.Wiring),
            Cause("a failing camshaft position sensor, when P0340 comes with this code", RepairKind.CamSensor),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = Misfire,
        fix = "The engine computer did not see the coil fire. If P0340 is stored too, fix that first. Clean and reseat the coil and " +
            "distributor connectors. On an engine with a coil for each plug, swap the coil of the misfiring cylinder with " +
            "another one and see if the misfire moves. On an engine with a distributor, the coil sits inside it.",
        cost = CostRange(lowUsd = 50, highUsd = 600),
    ),
    CodePlaybook(
        codes = codes("P1336"),
        causes = listOf(
            Cause("a chipped tooth on the flywheel or drive plate", RepairKind.EngineMechanical),
            Cause("a failing crankshaft position sensor, or metal stuck to its tip", RepairKind.CrankSensor),
            Cause("damaged or badly routed sensor wiring that picks up electrical noise", RepairKind.Wiring),
        ),
        test = null,
        fix = "This sensor reads the teeth of the flywheel at the transmission. Pull it out, wipe its tip clean, and look at its wire " +
            "and connector. Turn the engine by hand and look at the teeth through the sensor hole before you buy parts.",
        cost = CostRange(lowUsd = 20, highUsd = 400),
    ),
    CodePlaybook(
        codes = codes("P1105"),
        causes = listOf(
            Cause("a cracked, loose or blocked hose at the MAP/BARO switch valve", RepairKind.VacuumLeak),
            Cause("a stuck MAP/BARO switch valve", RepairKind.Other),
            Cause("damaged wiring at the valve", RepairKind.Wiring),
            Cause("a failed pressure sensor", RepairKind.MapSensor),
        ),
        test = null,
        fix = "This small valve switches the pressure sensor between outside air and the intake manifold. Check its hoses for cracks " +
            "and blockage, then its connector. The valve should click when it is powered. If it does not, replace it. If it clicks " +
            "and the hoses are clear, suspect the pressure sensor.",
        cost = CostRange(lowUsd = 20, highUsd = 250),
    ),
    CodePlaybook(
        codes = codes("P1148"),
        causes = listOf(
            Cause("a failed front oxygen sensor", RepairKind.FrontOxygenSensor),
            Cause("a failed sensor heater or its fuse", RepairKind.FrontOxygenSensor, RepairKind.Wiring),
            Cause("damaged wiring at the sensor", RepairKind.Wiring),
        ),
        test = OxygenSensorCheck(bank = 1, sensor = 1),
        fix = "The engine never started to correct its fuel mixture from the front oxygen sensor. Check for other oxygen sensor codes " +
            "and fix those first. Then check the sensor's fuse and connector, then replace the sensor.",
        cost = CostRange(lowUsd = 100, highUsd = 520),
    ),
    CodePlaybook(
        codes = codes("P1400"),
        causes = listOf(
            Cause("damaged wiring or a loose connector at the EGR control solenoid", RepairKind.Wiring),
            Cause("a failed EGR control solenoid", RepairKind.EgrValve),
        ),
        test = null,
        fix = "This is an electrical fault. With the key on and the engine off, unplug and replug the solenoid's connector and listen " +
            "for a click. If it does not click, check its wiring, then replace it.",
        cost = EGR_COST,
    ),
    CodePlaybook(
        codes = codes("P1401"),
        causes = listOf(
            Cause("damaged wiring or a loose connector at the EGR temperature sensor", RepairKind.Wiring),
            Cause("a failed EGR temperature sensor", RepairKind.EgrSensor),
            Cause("less often, an EGR valve or passage that lets no exhaust gas through", RepairKind.EgrValve),
        ),
        test = null,
        fix = "This sensor only checks that exhaust gas flows through the EGR valve, so a bad one does not change how the car drives. " +
            "Check its connector and wiring first, then the sensor. If both are good, watch the EGR valve's stem with the engine " +
            "warm. It should lift as you rev the engine.",
        cost = EGR_COST,
    ),
    CodePlaybook(
        codes = codes("P1402"),
        causes = listOf(
            Cause("an EGR valve that is stuck open or leaks", RepairKind.EgrValve),
            Cause("a failed EGR control solenoid or back pressure valve (EGRC-BPT)", RepairKind.EgrValve),
            Cause("a failed EGR temperature sensor", RepairKind.EgrSensor),
            Cause("damaged wiring at the solenoid or the sensor", RepairKind.Wiring),
        ),
        test = null,
        fix = "Exhaust gas is flowing when it should not. Watch the EGR valve's stem with the engine warm. It should stay shut at idle " +
            "and drop back without sticking after you rev the engine. Clean or replace the valve if it stays open. If the valve " +
            "works, check the control solenoid and the back pressure valve, then the EGR temperature sensor.",
        cost = EGR_COST,
    ),
    CodePlaybook(
        codes = codes("P1440"),
        causes = listOf(
            Cause("a loose, worn or wrong fuel cap", RepairKind.FuelCap),
            Cause("a cracked or loose vapor hose", RepairKind.EvapLeak),
            Cause("a vent or purge valve that does not seal", RepairKind.VentValve, RepairKind.PurgeValve),
        ),
        test = null,
        fix = "Tighten the fuel cap, look at its seal, and fit a genuine Nissan cap, since a wrong one can set the code. If P1448 is " +
            "stored too, fix the vent valve first. Then have a shop smoke test the vapor lines. $VAPOR_FAULT_IS_SAFE_TO_DRIVE",
        cost = CostRange(lowUsd = 20, highUsd = 600),
    ),
    CodePlaybook(
        codes = codes("P1444", "P1445", "P1492", "P1493"),
        causes = listOf(
            Cause("a purge valve that sticks open or shut", RepairKind.PurgeValve),
            Cause("charcoal, dirt or water in the vapor lines", RepairKind.EvapLeak),
            Cause("a cracked, loose or swapped vapor hose", RepairKind.EvapLeak),
            Cause("damaged wiring at the valve", RepairKind.Wiring),
        ),
        test = null,
        fix = "Pull the purge hose at idle. Steady suction with the engine cold points to a valve stuck open. Tap black dust out of the " +
            "hose into your hand. Charcoal means the canister is breaking up, so replace it and have the vapor lines blown clean, or " +
            "it will ruin a new valve. $VAPOR_FAULT_IS_SAFE_TO_DRIVE",
        cost = VAPOR_VALVE_COST,
    ),
    CodePlaybook(
        codes = codes("P1446", "P1448"),
        causes = listOf(
            Cause("a vent valve stuck by rust, dirt or water", RepairKind.VentValve),
            Cause("a blocked vent hose or filter at the canister", RepairKind.EvapLeak),
            Cause("damaged wiring at the valve", RepairKind.Wiring),
        ),
        test = null,
        fix = "The vent valve sits at the charcoal canister, where road water and dirt reach it. Take it off, look for rust, and see " +
            "that it clicks and seals when it is powered. Check that the vent hose is clear, since insects nest in it. " + VAPOR_FAULT_IS_SAFE_TO_DRIVE,
        cost = VAPOR_VALVE_COST,
    ),
    CodePlaybook(
        codes = codes("P1447"),
        causes = listOf(
            Cause("a purge valve stuck shut", RepairKind.PurgeValve),
            Cause("a cracked, blocked or loose purge hose", RepairKind.EvapLeak),
            Cause("a failed vapor pressure sensor", RepairKind.TankPressureSensor),
            Cause("a blocked charcoal canister", RepairKind.EvapLeak),
        ),
        test = null,
        fix = "The engine is not pulling vapor out of the canister. If P0510 is stored too, fix that first. Then follow the purge hose " +
            "from the intake to the canister for cracks and blockage, and check that the purge valve opens. $VAPOR_FAULT_IS_SAFE_TO_DRIVE",
        cost = VAPOR_VALVE_COST,
    ),
    CodePlaybook(
        codes = codes("P1441"),
        causes = listOf(
            Cause("on a 2000s car, a very small vapor leak, often a loose or worn gas cap", RepairKind.FuelCap, RepairKind.EvapLeak),
            Cause("on a 1990s car, a failed vacuum cut bypass valve, on the vapor line between the tank and the canister", RepairKind.Other),
            Cause("a cracked, loose or misrouted vapor hose", RepairKind.EvapLeak),
            Cause("damaged wiring at the valve", RepairKind.Wiring),
        ),
        test = null,
        fix = "Nissan used this code for two faults, so go by the car's year. Tighten or replace the gas cap first, since it is the " +
            "cheapest check. Then look over the vapor hoses, or have a shop find the leak with smoke. $VAPOR_FAULT_IS_SAFE_TO_DRIVE",
        cost = VAPOR_VALVE_COST,
    ),
    CodePlaybook(
        codes = codes("P1490", "P1491"),
        causes = listOf(
            Cause("a failed vacuum cut bypass valve, on the vapor line between the tank and the canister", RepairKind.Other),
            Cause("damaged wiring at the valve", RepairKind.Wiring),
            Cause("a blocked or misrouted vapor hose", RepairKind.EvapLeak),
        ),
        test = null,
        fix = "The bypass valve opens only while the car tests its own fuel tank for leaks. Check its connector and hoses, and see that " +
            "it clicks when it is powered. $VAPOR_FAULT_IS_SAFE_TO_DRIVE",
        cost = VAPOR_VALVE_COST,
    ),
    CodePlaybook(
        codes = codes("P1605"),
        causes = listOf(
            Cause("a fault stored in the transmission computer", RepairKind.Other),
            Cause("damaged wiring between the transmission computer and the engine computer", RepairKind.Wiring),
            Cause("less often, one of the two computers", RepairKind.Computer),
        ),
        test = null,
        fix = "The engine computer lost its line to the transmission computer. Fix any other transmission code first and clear both " +
            "computers. If this code comes back alone, check the wiring between them.",
        cost = CostRange(lowUsd = 50, highUsd = 600),
    ),
    CodePlaybook(
        codes = codes("P1705"),
        causes = listOf(
            Cause("a worn or badly set throttle position sensor", RepairKind.ThrottlePositionSensor),
            Cause("damaged wiring from the sensor to the transmission computer", RepairKind.Wiring),
        ),
        test = SensorReadingCheck(Sensor.Throttle),
        fix = "The transmission computer gets a bad throttle signal, so it may shift at the wrong time. Check the throttle position " +
            "sensor's reading as you press the pedal slowly, then its adjustment and wiring.",
        cost = CostRange(lowUsd = 50, highUsd = 500),
    ),
    CodePlaybook(
        codes = codes("P1706"),
        causes = listOf(
            Cause("a worn or badly set park/neutral switch", RepairKind.TransmissionInternal),
            Cause("damaged wiring at the switch, on the side of the transmission", RepairKind.Wiring),
        ),
        test = null,
        fix = "Set the parking brake, hold the foot brake, and see if the engine cranks in Park and Neutral only. If not, check the " +
            "switch's connector, then its adjustment, then replace it. On a manual car, check the neutral switch on the gearbox and " +
            "its plug instead.",
        cost = GEARBOX_SWITCH_COST,
    ),
    CodePlaybook(
        codes = codes("P1760"),
        causes = listOf(
            Cause("a failed overrun clutch solenoid", RepairKind.TransmissionSolenoid),
            Cause("damaged wiring or a loose connector at the transmission", RepairKind.Wiring),
            Cause("less often, the transmission computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The overrun clutch gives engine braking in the lower gears. Check the transmission's connector and wiring, then have a " +
            "shop measure the solenoid and listen for its click. It sits inside the transmission, above the oil pan.",
        cost = CostRange(lowUsd = 50, highUsd = 1_000),
    ),
)
