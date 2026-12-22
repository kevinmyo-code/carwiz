package app.otto.garage.playbook

import app.otto.model.RepairKind

private const val LISTEN_FOR_THE_AIR_PUMP =
    "For up to about 105 seconds after a cold start, an electric pump blows fresh air into the exhaust, and the front oxygen " +
        "sensors must see it. Start the engine cold and listen for the pump."

internal val BMW_EMISSIONS_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P1421", "P1423", "P1432"),
        causes = listOf(
            Cause("a cracked or crumbled rubber vacuum hose to the secondary air check valve", RepairKind.VacuumLeak),
            Cause("a secondary air check valve that does not open or close", RepairKind.Other),
            Cause("a secondary air pump relay that sticks", RepairKind.Other),
            Cause("a dirty or failed vacuum control valve for the check valve", RepairKind.Other),
            Cause("a failed secondary air pump", RepairKind.Other),
        ),
        test = null,
        fix = "$LISTEN_FOR_THE_AIR_PUMP BMW's own fault guide says the pump is usually not the part that fails first. If the pump " +
            "runs, stop the engine, let it cool, and check the small rubber vacuum hoses to the check valve for cracks, then have " +
            "the valve tested with a hand vacuum pump. If the valve has no small hose, it is probably the later kind that the air " +
            "pump's own pressure opens, so check the valve itself instead. Fit new hoses dry, because grease or silicone spray can " +
            "make the valves stick. If the pump is silent, check its fuse, relay, and power. Do not fit a new pump next to a leaking " +
            "check valve, because hot exhaust can get back through the valve and damage the pump.",
        cost = CostRange(lowUsd = 25, highUsd = 850),
    ),
    CodePlaybook(
        codes = codes("P1413", "P1414", "P1420", "P1453"),
        causes = listOf(
            Cause("a broken wire, or a loose or corroded connector, at the secondary air pump relay or the vacuum control valve", RepairKind.Wiring),
            Cause("a failed secondary air pump relay", RepairKind.Other),
            Cause("a failed vacuum control valve for the secondary air check valve", RepairKind.Other),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The engine computer found an open or a short in the wire that switches the secondary air pump relay or its vacuum " +
            "control valve. $LISTEN_FOR_THE_AIR_PUMP If it is silent, check the pump's fuse and swap in a known good relay of the " +
            "same type. Then check the connector and wire at the relay and at the vacuum control valve.",
        cost = CostRange(lowUsd = 20, highUsd = 250),
    ),
    EVAP_PLAYBOOKS.playbookFor("P0441").copy(codes = codes("P1422")),
    EVAP_PLAYBOOKS.playbookFor("P0443").copy(codes = codes("P1438", "P1439", "P1440")),
    CodePlaybook(
        codes = codes("P1475", "P1476", "P1477"),
        causes = listOf(
            Cause("a cracked, loose, or blocked vacuum line or T fitting that feeds the leak check pump from the engine", RepairKind.VacuumLeak),
            Cause("a pinched or blocked fuel vapor hose, mainly with P1476, except on 1999 and 2000 sixes", RepairKind.EvapLeak),
            Cause("a broken wire, or a loose or corroded connector, at the leak check pump", RepairKind.Wiring),
            Cause("a failed leak check pump, or with P1476 on 1999 and 2000 sixes, the switch inside it", RepairKind.Other),
        ),
        test = null,
        fix = "This car checks its fuel tank for leaks with a pump that runs on engine vacuum. The code says the pump did not move " +
            "as expected, so it does not prove a leak. With the engine off, check the vacuum line and its T fitting at the engine " +
            "first. On the 1999 and 2000 M52TU engine, BMW replaces a blocked T with a changed part, 11 72 1 439 973. Then check " +
            "the hoses, the connector, and the wiring at the pump. Fit a new pump last.",
        cost = CostRange(lowUsd = 20, highUsd = 500),
    ),
    CodePlaybook(
        codes = codes("P1441", "P1442", "P1443", "P1470"),
        causes = listOf(
            Cause("a broken wire, or a loose or corroded connector, at the fuel tank leak check pump", RepairKind.Wiring),
            Cause("a failed solenoid inside the leak check pump, which is sold as one part", RepairKind.Other),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The engine computer found an open or a short in the circuit of the fuel tank leak check pump. That is an electrical " +
            "fault, not a leak. Check the pump's connector for corrosion and its wires for damage, then replace the pump if the " +
            "circuit is good.",
        cost = CostRange(lowUsd = 20, highUsd = 500),
    ),
    CodePlaybook(
        codes = codes("P1434", "P1444", "P1445", "P1446", "P1447", "P1448", "P1449", "P1450", "P1451", "P1452", "P1472", "P1473"),
        causes = listOf(
            Cause("moisture in the fuel tank leak check module (DMTL), which can set the code once", RepairKind.Other),
            Cause("a broken wire, or a loose or corroded connector, at the leak check module", RepairKind.Wiring),
            Cause("a failed leak check module, which holds the pump motor and its valve", RepairKind.Other),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "A small electric pump near the fuel tank checks the fuel vapor system for leaks. This code points to that module or " +
            "its circuit, so it does not prove a leak, and a smoke test will not find the fault. BMW found that most of the modules " +
            "its dealers replaced were good. Clear the code first. If it comes back, check the module's connector for corrosion and its " +
            "wires for damage. If they are good, have a shop run BMW's tank leak test before you buy the module.",
        cost = CostRange(lowUsd = 20, highUsd = 500),
    ),
)
