package app.otto.garage.playbook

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
            "low or dirty transmission fluid",
            "a failed shift solenoid",
            "a worn or sticking valve body",
            "a damaged wire, or a loose or corroded connector, at the transmission or its module",
            "a failed sensor, such as a transmission speed or range sensor, or the coolant temperature sensor",
            "wear inside the transmission",
            "less often, the transmission module itself",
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
            "a failed input or turbine speed sensor",
            "a damaged wire, or a loose or corroded connector, at the sensor, sometimes soaked by a fluid leak",
            "low or dirty transmission fluid",
            "metal debris on the sensor's tip, or a damaged reluctor ring, the toothed ring the sensor reads",
            "a failed output speed sensor, shift solenoid or valve body",
            "rarely, the transmission or engine computer",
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
            "a failed output speed sensor",
            "a damaged wire, or a loose or corroded connector, at the sensor",
            "low or dirty transmission fluid",
            "a failed input speed sensor",
            "a failed shift solenoid or a valve body fault",
            "rarely, the transmission or engine computer",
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
            "a failed or misadjusted brake light switch at the brake pedal",
            "a blown brake light fuse, or a bad brake light bulb or socket",
            "a damaged wire, or a loose or corroded connector, in the switch's circuit",
            "rarely, the engine computer",
        ),
        test = null,
        fix = "Brake switch B tells the engine computer that the brake pedal is down, so it can release the torque converter " +
            "clutch and the cruise control. The fault is almost always in the brake light switch, its fuse or its wiring, not " +
            "in the transmission. Have someone watch the brake lights while you press the pedal: lights that never come on or " +
            "never go off confirm it. If the engine stalls when the car stops, get it fixed " +
            "before driving much. Generic OBD gives no live value for the brake switch, so the app has no live test for this code.",
        cost = CostRange(lowUsd = 100, highUsd = 150),
    ),
    CodePlaybook(
        codes = codes("P0730", "P0731", "P0732", "P0733", "P0734", "P0735", "P0736"),
        causes = listOf(
            "low, dirty or burnt transmission fluid",
            "a failed shift solenoid",
            "wear inside the transmission, such as worn clutches, which makes it slip",
            "a blocked fluid passage or a sticking valve body",
            "a torque converter clutch fault",
            "rarely, the transmission module",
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
            "a failed torque converter clutch solenoid",
            "low, dirty or burnt transmission fluid, or debris that blocks the valve body",
            "a damaged wire, or a loose or corroded connector, in the solenoid's circuit",
            "a worn torque converter or torque converter clutch",
            "a sticking valve body",
            "less often, the coolant temperature sensor, or the transmission or engine computer",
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
            "a failed shift solenoid A",
            "low or dirty transmission fluid",
            "a damaged wire, or a loose or corroded connector, at the solenoid",
            "a blocked fluid passage or a worn valve body",
            "wear inside the transmission",
            "rarely, the transmission or engine computer",
        ),
        test = null,
        fix = "On many cars, shift solenoid A works the shift from first to second gear. The car may shift roughly, stay in " +
            "one gear, or go into a limp mode that holds a gear and limits its speed. $CHECK_FLUID Then a shop checks the " +
            "solenoid's wiring and resistance before replacing it, since replacing solenoid A without a full diagnosis is the " +
            "most common mistake. On some cars the solenoid comes only with the valve body. $DRIVE_ONLY_TO_A_SHOP $NO_LIVE_TEST $REBUILD_COSTS_MORE",
        cost = CostRange(lowUsd = 50, highUsd = 1_000),
    ),
)
