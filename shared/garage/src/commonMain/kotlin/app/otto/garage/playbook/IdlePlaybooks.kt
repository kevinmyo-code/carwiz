package app.otto.garage.playbook

import app.otto.model.RepairKind

private const val ELECTRONIC_THROTTLE =
    "Most newer cars have an electronic throttle and no separate idle air control valve: the throttle body sets the idle " +
        "itself, so the part to clean or replace is the throttle body."

private const val RELEARN =
    "After cleaning or replacing the throttle body or the valve, or after the battery was disconnected, many cars need an " +
        "idle relearn, which the owner's manual or a shop can do."

private const val WIPE_THE_THROTTLE =
    "With the engine and the ignition off, wipe the carbon off the throttle bore and plate with a cloth dampened with throttle " +
        "body cleaner. On an electronic throttle, never spray cleaner into it and never push the plate with the key on: that can " +
        "ruin the throttle body, and the plate can close on a finger."

private const val CLEAN_AND_LOOK =
    "Look for a vacuum leak first: listen for a hiss at idle, and check the intake and PCV hoses, or ask a shop for a smoke " +
        "test. Then clean the throttle body. $WIPE_THE_THROTTLE"

private val IDLE_CONTROL_COST = CostRange(lowUsd = 80, highUsd = 710)

internal val IDLE_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P0505"),
        causes = listOf(
            Cause("a vacuum leak, such as a cracked intake or PCV hose", RepairKind.VacuumLeak),
            Cause("carbon in the throttle body or its idle air passages", RepairKind.ThrottleBody),
            Cause("a sticking or failed idle air control valve, or on most newer cars, the electronic throttle body", RepairKind.IdleAirControl, RepairKind.ThrottleBody),
            Cause("a damaged wire, or a loose or corroded connector, at the valve or the throttle body", RepairKind.Wiring),
            Cause("an idle relearn still needed after the battery was disconnected", RepairKind.Other),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = IdleSpeed,
        fix = "$CLEAN_AND_LOOK $ELECTRONIC_THROTTLE $RELEARN",
        cost = IDLE_CONTROL_COST,
    ),
    CodePlaybook(
        codes = codes("P0506"),
        causes = listOf(
            Cause("carbon in the throttle body or its idle air passages", RepairKind.ThrottleBody),
            Cause("a vacuum leak, or a stuck PCV valve", RepairKind.VacuumLeak),
            Cause("a sticking idle air control valve, or on most newer cars, the electronic throttle body", RepairKind.IdleAirControl, RepairKind.ThrottleBody),
            Cause("a clogged air filter or a collapsed intake duct", RepairKind.AirIntake),
            Cause("a faulty power steering pressure switch", RepairKind.Other),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = IdleSpeed,
        fix = "$CLEAN_AND_LOOK Check the air filter. $ELECTRONIC_THROTTLE $RELEARN",
        cost = IDLE_CONTROL_COST,
    ),
    CodePlaybook(
        codes = codes("P0507"),
        causes = listOf(
            Cause("a vacuum leak, such as a cracked intake, PCV or EVAP hose", RepairKind.VacuumLeak),
            Cause("a sticking idle air control valve, or carbon in the throttle body", RepairKind.IdleAirControl, RepairKind.ThrottleBody),
            Cause("on most newer cars, the electronic throttle body or its motor", RepairKind.ThrottleBody),
            Cause("a coolant temperature sensor that reads cold, so the engine computer holds a fast idle", RepairKind.CoolantTempSensor),
            Cause("a weak alternator or charging fault, which makes the engine computer raise the idle", RepairKind.Other),
            Cause("a faulty power steering pressure switch", RepairKind.Other),
        ),
        test = IdleSpeed,
        fix = "$CLEAN_AND_LOOK If the idle stays high, a shop tests the charging system and the coolant temperature sensor. " +
            "$ELECTRONIC_THROTTLE $RELEARN",
        cost = IDLE_CONTROL_COST,
    ),
    CodePlaybook(
        codes = codes("P0508", "P0509"),
        causes = listOf(
            Cause("carbon in the throttle bore that makes the idle air control valve work too hard", RepairKind.ThrottleBody),
            Cause("a damaged wire, or a loose or corroded connector, at the idle air control valve", RepairKind.Wiring),
            Cause("a failed idle air control valve", RepairKind.IdleAirControl),
            Cause("a vacuum leak", RepairKind.VacuumLeak),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "Clean the throttle bore first, since shops often replace the valve when carbon was the cause. $WIPE_THE_THROTTLE " +
            "Then check the valve's connector and wiring, and replace the valve only once they check out. These codes " +
            "come from a separate idle air control valve, which mostly older cars have. Generic OBD gives no live value for " +
            "the valve's circuit, so the app has no live test for these codes. $RELEARN",
        cost = CostRange(lowUsd = 100, highUsd = 630),
    ),
)
