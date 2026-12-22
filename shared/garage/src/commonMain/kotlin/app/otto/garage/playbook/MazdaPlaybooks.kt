package app.otto.garage.playbook

import app.otto.model.RepairKind

private const val ON_THE_NB = "These steps come from Mazda's manual for the 1999 to 2001 Miata."

private val GENERATOR_COST = CostRange(lowUsd = 416, highUsd = 656)

internal val MAZDA_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P1170"),
        causes = listOf(
            Cause("a worn front oxygen sensor or its heater", RepairKind.FrontOxygenSensor),
            Cause("an air leak in the intake, a vacuum hose, or the PCV valve", RepairKind.VacuumLeak),
            Cause("an exhaust leak", RepairKind.ExhaustLeak),
            Cause("fuel pressure that is off, a clogged fuel filter, or a bad injector", RepairKind.FuelPressure, RepairKind.FuelInjector),
            Cause("a mass air flow sensor or coolant temperature sensor that reads wrong", RepairKind.MafSensor, RepairKind.CoolantTempSensor),
            Cause("a weak spark", RepairKind.IgnitionCoil, RepairKind.SparkPlugs),
            Cause("a damaged wire or a loose connector", RepairKind.Wiring),
        ),
        test = OxygenSensorCheck(bank = 1, sensor = 1),
        fix = "The front oxygen sensor signal stopped switching between rich and lean. That can be a worn sensor, or a real fuel or " +
            "air problem that it is reporting. Check for exhaust and vacuum leaks and look at the fuel trims before buying a sensor. $ON_THE_NB",
        cost = CostRange(lowUsd = 100, highUsd = 520),
    ),
    CodePlaybook(
        codes = codes("P1345"),
        causes = listOf(
            Cause("a dirty or failed camshaft position sensor", RepairKind.CamSensor),
            Cause("a broken or shorted wire, or a loose connector, at the camshaft position sensor", RepairKind.Wiring),
            Cause("a crankshaft position sensor that is failing or sits too far from the pulley's teeth", RepairKind.CrankSensor),
        ),
        test = null,
        fix = "The engine computer sees the engine turning but gets no signal from the camshaft position sensor. Check the sensor's " +
            "three-wire connector and its wiring first: power from the main relay, and the signal wire to the engine computer. Then " +
            "take the sensor out and wipe it clean. Check the crankshaft sensor too, because Mazda lists it for this code. Its gap to " +
            "the pulley's teeth should be 0.5 to 1.5 millimeters. Buy a camshaft sensor last. Generic OBD gives no live value for this " +
            "signal, so the app has no live test for this code. $ON_THE_NB",
        cost = CostRange(lowUsd = 100, highUsd = 450),
    ),
    CodePlaybook(
        codes = codes("P1449"),
        causes = listOf(
            Cause("a failed canister drain cut valve, which is the vent valve of the fuel vapor system", RepairKind.VentValve),
            Cause("a broken or shorted wire, or a loose connector, at that valve", RepairKind.Wiring),
        ),
        test = null,
        fix = "This is an electrical fault in the canister drain cut valve, not a fuel cap leak. With the valve unplugged and the key " +
            "on, check for battery voltage at the connector, then check that the valve's coil has continuity. Replace the valve " +
            "if the coil is open, or repair the wire if the voltage is missing. $ON_THE_NB",
        cost = CostRange(lowUsd = 100, highUsd = 600),
    ),
    CodePlaybook(
        codes = codes("P1450"),
        causes = listOf(
            Cause("a purge valve stuck open, which pulls engine vacuum on the fuel tank", RepairKind.PurgeValve),
            Cause("a canister drain cut valve stuck closed, so the tank cannot breathe", RepairKind.VentValve),
            Cause("a clogged charcoal canister, vent filter, or drain hose", RepairKind.EvapLeak, RepairKind.VentValve),
            Cause("a tank pressure sensor that reads wrong", RepairKind.TankPressureSensor),
            Cause("a damaged wire or a loose connector", RepairKind.Wiring),
        ),
        test = null,
        fix = "The computer saw too much vacuum in the fuel tank after a cold start, so look for a blockage or a stuck valve rather " +
            "than a leak. Check the purge valve first: with its hose off and the valve switched off, it should not pass air. Then " +
            "check that the canister drain cut valve opens, and that the canister, its filter, and its hoses are clear. $ON_THE_NB",
        cost = CostRange(lowUsd = 50, highUsd = 600),
    ),
    CodePlaybook(
        codes = codes("P1496", "P1497", "P1498", "P1499"),
        causes = listOf(
            Cause("a failed coil in the electric motor that moves the EGR valve", RepairKind.EgrValve),
            Cause("a broken or shorted wire, or a loose connector, at the EGR valve", RepairKind.Wiring),
        ),
        test = null,
        fix = "The EGR valve is moved by a small motor with four coils, and each code names one coil. Check the valve's connector for " +
            "battery voltage with the key on, then the wire to the engine computer, then the coil's continuity. Replace the valve " +
            "if a coil is open. All four codes at once point to the shared power feed or the connector. $ON_THE_NB",
        cost = CostRange(lowUsd = 100, highUsd = 600),
    ),
    CodePlaybook(
        codes = codes("P1504"),
        causes = listOf(
            Cause("a failed idle air control valve", RepairKind.IdleAirControl),
            Cause("a broken or shorted wire, or a loose connector, at the idle air control valve", RepairKind.Wiring),
        ),
        test = null,
        fix = "The computer sees no voltage from the idle air control valve while driving. Check the valve's two-wire connector for " +
            "corrosion and a loose fit, then both wires back to the engine computer, then test the valve. Replace it once the wiring checks out. $ON_THE_NB",
        cost = CostRange(lowUsd = 100, highUsd = 630),
    ),
    CodePlaybook(
        codes = codes("P1562"),
        causes = listOf(
            Cause("a broken wire, blown fuse, or poor connection in the battery feed that keeps the engine computer's memory alive", RepairKind.Wiring),
        ),
        test = null,
        fix = "The engine computer lost the constant battery feed that holds its memory. If the battery was just disconnected or went " +
            "flat, clear the code and see if it returns. If it does, check the battery terminals, the fuses, and the wire from " +
            "the battery to the engine computer. $ON_THE_NB",
        cost = CostRange(lowUsd = 20, highUsd = 250),
    ),
    CodePlaybook(
        codes = codes("P1631"),
        causes = listOf(
            Cause("a broken drive belt, or one that came off", RepairKind.Other),
            Cause("a generator, also called an alternator, that no longer charges", RepairKind.Other),
            Cause("a broken or shorted wire, or a loose connector, between the generator and the engine computer", RepairKind.Wiring),
        ),
        test = null,
        fix = "The computer asked the generator for current and got almost no voltage back. Look at the belt first, with the engine off. " +
            "If it is broken or off, do not drive: the same belt turns the water pump, so the engine will soon overheat. If the belt is " +
            "good, check the generator's plug, then measure the battery with the engine running. A battery that does not rise above its " +
            "engine-off voltage is not being charged, and the car will soon stop. $ON_THE_NB",
        cost = GENERATOR_COST,
    ),
    CodePlaybook(
        codes = codes("P1633"),
        causes = listOf(
            Cause("on a Miata, Protege, or MPV, a generator, also called an alternator, that overcharges", RepairKind.Other),
            Cause("on those three, a broken or shorted wire between the generator and the engine computer", RepairKind.Wiring),
            Cause(
                "on a 626, Tribute, or B-Series, a blown fuse or a broken wire in the battery feed that keeps the engine computer's memory alive",
                RepairKind.Wiring,
            ),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The meaning depends on the car. On a Miata, Protege, or MPV, the computer saw about 16 volts or more at the battery, or more " +
            "than about 18 volts from the generator. Measure the battery with the engine running. If it is near 16 volts, stop driving, " +
            "since it can boil the battery and damage electronics. Check the generator's plug and wires before replacing the generator. " +
            "$ON_THE_NB On a 626, a Tribute, or a B-Series truck, the engine computer's memory lost its battery feed instead. There, check " +
            "the battery terminals, the fuse for that feed, which is the ROOM fuse on the 626, and its wire.",
        cost = GENERATOR_COST,
    ),
    CodePlaybook(
        codes = codes("P1634"),
        causes = listOf(
            Cause("a loose, corroded, or broken connection in the thick cable from the generator to the battery", RepairKind.Wiring),
            Cause("a worn out battery", RepairKind.Other),
            Cause("a failed generator, also called an alternator", RepairKind.Other),
        ),
        test = null,
        fix = "The generator makes high voltage, but the battery stays low, so the charge is not getting through. With the battery " +
            "disconnected, check the large terminal on the back of the generator and the cable to the battery, then test the " +
            "battery. Test the generator last. $ON_THE_NB",
        cost = CostRange(lowUsd = 20, highUsd = 656),
    ),
)
