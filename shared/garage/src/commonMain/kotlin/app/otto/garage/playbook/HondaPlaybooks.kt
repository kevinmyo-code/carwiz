package app.otto.garage.playbook

import app.otto.model.RepairKind

private const val OIL_LEVEL_FIRST =
    "Check the engine oil level on the dipstick first. VTEC, which switches the valves to a hotter cam at high rpm, runs on oil pressure, so low or old oil alone can set this code."

private const val NO_LIVE_VALUE = "Generic OBD gives no live value for this, so the app has no live test for this code."

private const val ISUZU_BUILT_THE_PASSPORT = "Isuzu built the Passport and the Acura SLX, and they use some codes for other faults."

private const val EVAP_COLD_CHECK = "The computer runs this leak check only now and then, so the code can take days to return or to stay away."

private val AIR_FUEL_SENSOR_COST = CostRange(lowUsd = 100, highUsd = 520)

internal val HONDA_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P1259"),
        causes = listOf(
            Cause("low or dirty engine oil", RepairKind.EngineOil),
            Cause("a failed VTEC oil pressure switch", RepairKind.ValveTiming),
            Cause("a clogged screen or a stuck valve in the VTEC solenoid", RepairKind.ValveTiming),
            Cause("a damaged wire, or a loose connector, at the VTEC solenoid or the pressure switch", RepairKind.Wiring),
            Cause("rarely, low oil pressure inside the engine", RepairKind.EngineMechanical),
        ),
        test = null,
        fix = "$OIL_LEVEL_FIRST Fix the level, clear the code, and drive. If it returns, unplug the VTEC oil pressure switch with the engine " +
            "off: its two terminals should connect to each other. If they do not, replace the switch. The solenoid coil should read " +
            "14 to 30 ohms. If both pass, take the solenoid off and clean or replace its screen. A shop can then measure the oil " +
            "pressure with VTEC on. $NO_LIVE_VALUE",
        cost = CostRange(lowUsd = 30, highUsd = 980),
    ),
    CodePlaybook(
        codes = codes("P1009"),
        causes = listOf(
            Cause("low or dirty engine oil", RepairKind.EngineOil),
            Cause("a clogged VTC strainer, the small oil screen that feeds the intake cam's timing control", RepairKind.ValveTiming, RepairKind.EngineOil),
            Cause("a sticking VTC oil control solenoid valve", RepairKind.ValveTiming),
            Cause("a worn VTC actuator, the oil-driven gear on the end of the intake cam", RepairKind.ValveTiming),
            Cause("engine computer software that needs an update", RepairKind.Computer),
        ),
        test = null,
        fix = "VTC moves the intake cam with oil pressure. Check the oil level first, and change the oil and filter if it is low, dirty, or " +
            "overdue. If the code returns, check the VTC strainer behind the drive belt tensioner, then the VTC solenoid valve, and the " +
            "actuator last. If P0341 is stored too, solve P1009 first. $NO_LIVE_VALUE",
        cost = CostRange(lowUsd = 30, highUsd = 1_950),
    ),
    CodePlaybook(
        codes = codes("P1077", "P1078"),
        causes = listOf(
            Cause("a sticking intake runner solenoid valve", RepairKind.Other),
            Cause("a loose, cracked, or misrouted vacuum hose at the runner valve", RepairKind.VacuumLeak),
            Cause("a damaged wire, or a loose connector, at the solenoid valve or the runner position sensor", RepairKind.Wiring),
            Cause("a runner valve that sticks inside the intake manifold", RepairKind.Other),
        ),
        test = null,
        fix = "The intake manifold has flaps that switch between long and short air paths. P1077 means they are wrong at low rpm, and P1078 " +
            "at high rpm. Check the small vacuum hoses first, then the solenoid valve and its wiring. Replace the runner valve assembly last. $NO_LIVE_VALUE",
        cost = CostRange(lowUsd = 260, highUsd = 1_325),
    ),
    CodePlaybook(
        codes = codes("P1157", "P1162", "P1163", "P1164", "P1172"),
        causes = listOf(
            Cause("a worn or water-damaged air-fuel ratio sensor, the sensor ahead of the catalytic converter", RepairKind.FrontOxygenSensor),
            Cause("a damaged wire, or a loose or dirty connector, at the sensor", RepairKind.Wiring),
            Cause("engine computer software that needs an update", RepairKind.Computer),
        ),
        test = null,
        fix = "Look at the sensor's connector and wiring first, then clear the code and drive. If the same code returns and the wiring is " +
            "sound, replace the sensor. Buy an air-fuel ratio sensor made for the car, not a plain oxygen sensor, because the two do not " +
            "swap. Ask a Honda dealer whether the engine computer has a software update for the code.",
        cost = AIR_FUEL_SENSOR_COST,
    ),
    CodePlaybook(
        codes = codes("P1166", "P1167"),
        causes = listOf(
            Cause("a failed heater inside the air-fuel ratio sensor, the sensor ahead of the catalytic converter", RepairKind.FrontOxygenSensor),
            Cause("a blown fuse or a failed relay for the sensor heater", RepairKind.Wiring),
            Cause("a damaged wire, or a loose connector, at the sensor", RepairKind.Wiring),
            Cause("rarely, the engine computer", RepairKind.Computer),
            Cause("on a 2000 to 2002 Passport with P1167, a faulty fuel injector or fuel pump", RepairKind.FuelInjector, RepairKind.FuelPressure),
        ),
        test = null,
        fix = "These codes are about the sensor's heater, not the fuel mixture. Check the heater fuses and the sensor relay, then the " +
            "connector. Replace the sensor if the power is good and the code returns. Buy an air-fuel ratio sensor made for the car, " +
            "because a plain or universal oxygen sensor will not work. $ISUZU_BUILT_THE_PASSPORT On a 2000 to 2002 Passport, P1167 means " +
            "the exhaust stayed rich while coasting, so have the fuel pressure and the injectors checked before you buy a sensor. $NO_LIVE_VALUE",
        cost = AIR_FUEL_SENSOR_COST,
    ),
    CodePlaybook(
        codes = codes("P1297", "P1298"),
        causes = listOf(
            Cause("a failed electric load detector, a small part in the under-hood fuse box that measures how much power the car draws", RepairKind.Other),
            Cause("a damaged wire, a blown fuse, or a poor ground at the detector", RepairKind.Wiring),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The engine computer uses the detector to run the alternator, so a bad one can cause odd idle or charging. P1297 means its " +
            "signal is low, and P1298 means it is high. $DETECTOR_BATTERY_FIRST Check its fuse and its connector, then replace the detector. " +
            "Afterward, warm the engine up and let it idle for 10 minutes with everything switched off, so it learns its idle again. $NO_LIVE_VALUE",
        cost = CostRange(lowUsd = 25, highUsd = 450),
    ),
    CodePlaybook(
        codes = codes("P1300", "P1399"),
        causes = listOf(
            Cause("worn spark plugs, or a weak coil, distributor cap, rotor, or plug wire", RepairKind.SparkPlugs, RepairKind.IgnitionCoil),
            Cause("exhaust gas recirculation ports clogged with carbon", RepairKind.EgrValve),
            Cause("valves out of adjustment", RepairKind.EngineMechanical),
            Cause("a vacuum leak", RepairKind.VacuumLeak),
            Cause("weak fuel pressure or a clogged injector", RepairKind.FuelPressure, RepairKind.FuelInjector),
        ),
        test = Misfire,
        fix = "The misfire moves between cylinders, so look for something all the cylinders share. Start with the spark plugs and ignition parts. " +
            "Honda engines also need their valve clearance checked, and on engines with EGR, Honda has pointed to clogged EGR ports. If the check " +
            "engine light flashes, ease off, because the misfire can ruin the catalytic converter.",
        cost = CostRange(lowUsd = 100, highUsd = 2_000),
    ),
    CodePlaybook(
        codes = codes("P1361", "P1362", "P1381", "P1382"),
        causes = listOf(
            Cause("on the 1990s fours, a failed cam or cylinder position sensor inside the distributor", RepairKind.CamSensor),
            Cause("a damaged wire, or a loose connector, at the sensor or the distributor", RepairKind.Wiring),
            Cause("electrical noise from a bad ignition coil, a missing coil shield, or the alternator", RepairKind.IgnitionCoil, RepairKind.Wiring),
            Cause("on the 2000s K-series, a failed cam position sensor", RepairKind.CamSensor),
            Cause("rarely, the engine computer", RepairKind.Computer),
            Cause("on a 1998 or 1999 Passport or Acura SLX with P1381, a broken wire between the ABS and engine computers", RepairKind.Wiring),
        ),
        test = null,
        fix = "Find where the sensor lives first. On 1990s Civics and Integras it is built into the distributor, so a dead sensor means a new " +
            "distributor, with its timing set by a timing light. On the K-series it is a separate sensor by the cams. Check the plug and wiring " +
            "first. P1361 and P1381 mean the signal drops out now and then, so noise or a loose plug fits. P1362 and P1382 mean no signal " +
            "at all. $ISUZU_BUILT_THE_PASSPORT On a 1998 or 1999 Passport or SLX, P1381 means the engine computer gets no signal from the " +
            "ABS computer, so look for ABS codes and check the wire between the two. $NO_LIVE_VALUE",
        cost = CostRange(lowUsd = 150, highUsd = 1_320),
    ),
    CodePlaybook(
        codes = codes("P1456"),
        causes = listOf(
            Cause("a loose fuel cap or a worn cap seal", RepairKind.FuelCap),
            Cause("a rusted or cracked filler neck", RepairKind.EvapLeak),
            Cause("a leaking hose or seal at the fuel tank", RepairKind.EvapLeak),
            Cause("a bypass solenoid valve that sticks", RepairKind.VentValve),
            Cause("a tank pressure sensor that reads wrong", RepairKind.TankPressureSensor),
        ),
        test = null,
        fix = "This is a fuel vapor leak on the tank side. Tighten the cap until it clicks three times, and look at its seal and the filler " +
            "neck it sits on. If the code returns, ask a shop for a smoke test of the tank side. $EVAP_COLD_CHECK",
        cost = CostRange(lowUsd = 20, highUsd = 600),
    ),
    CodePlaybook(
        codes = codes("P1457"),
        causes = listOf(
            Cause("a canister vent shut valve that sticks or has a bad O-ring", RepairKind.VentValve),
            Cause("a corroded or stuck bypass solenoid valve", RepairKind.VentValve),
            Cause("a leaking or cracked charcoal canister or its hoses", RepairKind.EvapLeak),
            Cause("a purge valve that does not close", RepairKind.PurgeValve),
        ),
        test = null,
        fix = "This is a fuel vapor leak on the canister side, so a new fuel cap will not fix it. Look at the charcoal canister, its hoses, and " +
            "the valves on it, which on many of these cars sit under the car and rust. To test them, $EVAP_VALVE_CLICK Then ask for a smoke " +
            "test of the canister side. $EVAP_COLD_CHECK",
        cost = CostRange(lowUsd = 50, highUsd = 600),
    ),
    CodePlaybook(
        codes = codes("P1486"),
        causes = listOf(
            Cause("a thermostat stuck open", RepairKind.Thermostat),
            Cause("low coolant", RepairKind.CoolingSystem),
            Cause("engine computer software that needs an update", RepairKind.Computer),
        ),
        test = Thermostat,
        fix = "The engine warms up too slowly for the computer. Check the coolant level with the engine cold. If the heater blows hot and the " +
            "temperature gauge reads normal, ask a Honda dealer about a software update before you replace the thermostat. If the engine " +
            "really runs cold, replace the thermostat.",
        cost = CostRange(lowUsd = 150, highUsd = 750),
    ),
    CodePlaybook(
        codes = codes("P1508", "P1509", "P1519"),
        causes = listOf(
            Cause("a failed idle air control valve", RepairKind.IdleAirControl),
            Cause("a damaged wire, or a loose or corroded connector, at the valve", RepairKind.Wiring),
            Cause("rarely, the engine computer", RepairKind.Computer),
            Cause(
                "on a 1996 to 1999 Passport or Acura SLX, a vacuum leak, or dirt in the throttle body or the valve's passage",
                RepairKind.VacuumLeak,
                RepairKind.ThrottleBody,
            ),
        ),
        test = null,
        fix = "These codes are about the valve's wiring and electrics, not dirt, so cleaning may not clear them. Check the valve's connector and " +
            "both ends of its wires, then replace the valve. If the idle hunts up and down with no code, clean the valve's screen and " +
            "look for a vacuum leak. $ISUZU_BUILT_THE_PASSPORT On a 1996 to 1999 Passport or SLX, P1508 means the idle stays too low, and " +
            "P1509 too high. There, look for a vacuum leak, a blocked intake, and dirt in the throttle body before you buy a valve. $NO_LIVE_VALUE",
        cost = CostRange(lowUsd = 100, highUsd = 630),
    ),
    CodePlaybook(
        codes = codes("P1607"),
        causes = listOf(
            Cause("a weak battery", RepairKind.Other),
            Cause("a fault inside the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The engine computer failed its own self-check. Honda says a low battery alone can set this code, so if the car has been slow to " +
            "start, have the battery tested first. Then clear the code, switch the key on, and wait 40 seconds. If the code returns, ask a dealer " +
            "for a software update. If that fails, the computer needs replacing, and the new one must match the car.",
        cost = CostRange(lowUsd = 100, highUsd = 1_500),
    ),
    CodePlaybook(
        codes = codes("P1705", "P1706"),
        causes = listOf(
            Cause("a worn or badly set range switch, the switch on the automatic transmission that reports the gear lever position", RepairKind.Other),
            Cause("a damaged wire, or a loose connector or ground, at the switch", RepairKind.Wiring),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "Only automatics set these codes. Set the parking brake and hold the foot brake, because the car can roll once the lever leaves " +
            "Park. With the key on and the engine off, move the lever through every position and watch the gear lights on the dash. More " +
            "than one light at once fits P1705, and no light fits P1706. If both codes are stored, solve P1705 first. Check the switch's " +
            "connector, then set or replace the switch. $NO_LIVE_VALUE",
        cost = CostRange(lowUsd = 130, highUsd = 1_200),
    ),
)
