package app.otto.garage.playbook

import app.otto.model.RepairKind

private const val NO_LIVE_TEST =
    "The app reads no live value from the transmission, and generic OBD has none for its fluid temperature or its shaft " +
        "speeds, so the app has no live test for this code."

private const val CHECK_FLUID =
    "Check the transmission fluid the way the owner's manual says: some cars are checked hot, in Park or Neutral, and some " +
        "have no dipstick, so a shop checks them. Low fluid means a leak, so fix the leak and fill it to the mark. Fluid that " +
        "is dark, smells burnt or holds metal bits needs a shop to change it and look for wear inside."

private const val DRIVE_ONLY_TO_A_SHOP =
    "If the car slips, shifts hard or will not shift, drive it gently and only as far as a shop, or have it towed."

private const val REBUILD_IS_THE_TOP =
    "The low end of the cost is a fluid service, and the high end is a rebuilt or replaced transmission."

private const val REBUILD_COSTS_MORE =
    "A rebuilt or replaced transmission, if the shop finds wear inside, costs more than this range."

private val SPEED_SENSOR_COST = CostRange(lowUsd = 100, highUsd = 510)
private val TRANSMISSION_REPAIR_COST = CostRange(lowUsd = 50, highUsd = 5_500)

internal val TRANSMISSION_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P0700"),
        causes = listOf(
            Cause("low or dirty transmission fluid", RepairKind.TransmissionFluid),
            Cause("a failed shift solenoid", RepairKind.TransmissionSolenoid),
            Cause("a worn or sticking valve body", RepairKind.ValveBody),
            Cause("a damaged wire, or a loose or corroded connector, at the transmission or its module", RepairKind.Wiring),
            Cause("a failed sensor, such as a transmission speed or range sensor, or the coolant temperature sensor", RepairKind.TransmissionSpeedSensor, RepairKind.CoolantTempSensor),
            Cause("wear inside the transmission", RepairKind.TransmissionInternal),
            Cause("less often, the transmission module itself", RepairKind.Computer),
        ),
        test = null,
        fix = "P0700 means the transmission module found a fault and asked the engine computer to turn on the light. It does " +
            "not say what the fault is. If the read shows another code that starts with P07, follow that code. If P0700 is " +
            "alone, the code that names the fault sits in the transmission module, so a shop or a scan tool that reads the " +
            "transmission module must read it before any part is replaced. $CHECK_FLUID $DRIVE_ONLY_TO_A_SHOP $NO_LIVE_TEST $REBUILD_IS_THE_TOP",
        cost = TRANSMISSION_REPAIR_COST,
    ),
    CodePlaybook(
        codes = codes("P0715", "P0716", "P0717", "P0718"),
        causes = listOf(
            Cause("a failed input or turbine speed sensor", RepairKind.TransmissionSpeedSensor),
            Cause("a damaged wire, or a loose or corroded connector, at the sensor, sometimes soaked by a fluid leak", RepairKind.Wiring),
            Cause("low or dirty transmission fluid", RepairKind.TransmissionFluid),
            Cause("metal debris on the sensor's tip, or a damaged reluctor ring, the toothed ring the sensor reads", RepairKind.TransmissionSpeedSensor),
            Cause("a failed output speed sensor, shift solenoid or valve body", RepairKind.TransmissionSpeedSensor, RepairKind.TransmissionSolenoid, RepairKind.ValveBody),
            Cause("rarely, the transmission or engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The transmission may shift hard or late, or stop shifting on its own. $DRIVE_ONLY_TO_A_SHOP Look at the sensor's " +
            "connector and wiring, and fix any fluid leak that reaches them, since a leak can ruin a new sensor's wiring too. " +
            "$CHECK_FLUID A shop checks the sensor's signal and its reluctor ring before replacing it, since replacing a sound " +
            "sensor is a common mistake. $NO_LIVE_TEST",
        cost = SPEED_SENSOR_COST,
    ),
    CodePlaybook(
        codes = codes("P0720", "P0721", "P0722", "P0723"),
        causes = listOf(
            Cause("a failed output speed sensor", RepairKind.TransmissionSpeedSensor),
            Cause("a damaged wire, or a loose or corroded connector, at the sensor", RepairKind.Wiring),
            Cause("low or dirty transmission fluid", RepairKind.TransmissionFluid),
            Cause("a failed input speed sensor", RepairKind.TransmissionSpeedSensor),
            Cause("a failed shift solenoid or a valve body fault", RepairKind.TransmissionSolenoid, RepairKind.ValveBody),
            Cause("rarely, the transmission or engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "The speedometer may jump or stop working, and shifts can be harsh or missing. $DRIVE_ONLY_TO_A_SHOP Look at the " +
            "sensor's connector and wiring first. $CHECK_FLUID A shop checks the sensor's signal before replacing it, since " +
            "replacing a sound sensor is a common mistake. $NO_LIVE_TEST",
        cost = SPEED_SENSOR_COST,
    ),
    CodePlaybook(
        codes = codes("P0719", "P0724"),
        causes = listOf(
            Cause("a failed or misadjusted brake light switch at the brake pedal", RepairKind.BrakeLightSwitch),
            Cause("a blown brake light fuse, or a bad brake light bulb or socket", RepairKind.Wiring),
            Cause("a damaged wire, or a loose or corroded connector, in the switch's circuit", RepairKind.Wiring),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "Brake switch B tells the engine computer that the brake pedal is down, so it can release the torque converter " +
            "clutch and the cruise control. The fault is almost always in the brake light switch, its fuse or its wiring, not " +
            "in the transmission. Have someone watch the brake lights while you press the pedal: lights that never come on or " +
            "never go off confirm it. If they never come on, do not drive the car until they work, since drivers behind get no " +
            "warning. If they never go off, some cars can be shifted out of Park without a foot on the brake, so always set the " +
            "parking brake. If the engine stalls when the car stops, get it fixed before driving much. Generic OBD gives no live " +
            "value for the brake switch, so the app has no live test for this code.",
        cost = CostRange(lowUsd = 100, highUsd = 150),
    ),
    CodePlaybook(
        codes = codes("P0730", "P0731", "P0732", "P0733", "P0734", "P0735", "P0736"),
        causes = listOf(
            Cause("low, dirty or burnt transmission fluid", RepairKind.TransmissionFluid),
            Cause("a failed shift solenoid", RepairKind.TransmissionSolenoid),
            Cause("wear inside the transmission, such as worn clutches, which makes it slip", RepairKind.TransmissionInternal),
            Cause("a blocked fluid passage or a sticking valve body", RepairKind.ValveBody),
            Cause("a torque converter clutch fault", RepairKind.TorqueConverter),
            Cause("rarely, the transmission module", RepairKind.Computer),
        ),
        test = null,
        fix = "The transmission is not turning at the speed it should in the gear it is in, which most often means it slips. " +
            "P0731 to P0735 name gears one to five, and P0736 is reverse. Start with the fluid, since topping it up or changing " +
            "it fixes some cars. $CHECK_FLUID Then a shop reads the transmission module, and checks the shift " +
            "solenoids and the wiring, before deciding on repairs inside the transmission. $DRIVE_ONLY_TO_A_SHOP $NO_LIVE_TEST $REBUILD_IS_THE_TOP",
        cost = TRANSMISSION_REPAIR_COST,
    ),
    CodePlaybook(
        codes = codes("P0740", "P0741", "P0742", "P0743", "P0744"),
        causes = listOf(
            Cause("a failed torque converter clutch solenoid", RepairKind.TransmissionSolenoid),
            Cause("low, dirty or burnt transmission fluid, or debris that blocks the valve body", RepairKind.TransmissionFluid, RepairKind.ValveBody),
            Cause("a damaged wire, or a loose or corroded connector, in the solenoid's circuit", RepairKind.Wiring),
            Cause("a worn torque converter or torque converter clutch", RepairKind.TorqueConverter),
            Cause("a sticking valve body", RepairKind.ValveBody),
            Cause("less often, the coolant temperature sensor, or the transmission or engine computer", RepairKind.CoolantTempSensor, RepairKind.Computer),
        ),
        test = null,
        fix = "The torque converter clutch locks the engine to the transmission at a steady cruise to save fuel. With these " +
            "codes it may not lock, so the car uses more fuel and the transmission runs hot, or it may stay locked, so the " +
            "engine stalls when the car stops. If the engine stalls at stops, do not drive it until it is fixed. $CHECK_FLUID " +
            "Then a shop checks the solenoid's wiring and resistance. Shops often replace a torque converter or a solenoid that " +
            "was fine when the wiring, the fluid or the valve body was at fault. $NO_LIVE_TEST $REBUILD_COSTS_MORE",
        cost = CostRange(lowUsd = 50, highUsd = 2_000),
    ),
    CodePlaybook(
        codes = codes("P0750", "P0751", "P0752", "P0753", "P0754"),
        causes = listOf(
            Cause("a failed shift solenoid A", RepairKind.TransmissionSolenoid),
            Cause("low or dirty transmission fluid", RepairKind.TransmissionFluid),
            Cause("a damaged wire, or a loose or corroded connector, at the solenoid", RepairKind.Wiring),
            Cause("a blocked fluid passage or a worn valve body", RepairKind.ValveBody),
            Cause("wear inside the transmission", RepairKind.TransmissionInternal),
            Cause("rarely, the transmission or engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "On many cars, shift solenoid A works the shift from first to second gear. The car may shift roughly, stay in " +
            "one gear, or go into a limp mode that holds a gear and limits its speed. $CHECK_FLUID Then a shop checks the " +
            "solenoid's wiring and resistance before replacing it, since replacing solenoid A without a full diagnosis is the " +
            "most common mistake. On some cars the solenoid comes only with the valve body. $DRIVE_ONLY_TO_A_SHOP $NO_LIVE_TEST $REBUILD_COSTS_MORE",
        cost = CostRange(lowUsd = 50, highUsd = 1_000),
    ),
)
