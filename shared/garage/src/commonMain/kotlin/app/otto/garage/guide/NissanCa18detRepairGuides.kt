package app.otto.garage.guide

import app.otto.garage.playbook.CarMatch

private val S13_CA18 = listOf(
    CarMatch("Nissan", S13_NAMES, 1989..1994, liters = 1.8),
    CarMatch("Nissan", setOf("Silvia", "Silvia S13", "S13 Silvia"), 1988..1990, liters = 1.8),
    CarMatch("Nissan", setOf("180SX", "180SX S13", "S13 180SX"), 1989..1990, liters = 1.8),
    CarMatch("Nissan", setOf("200SX", "200SX S13", "S13 200SX"), 1989..1994, liters = 1.8),
)

internal val NISSAN_CA18DET_REPAIR_GUIDES: List<RepairGuide> = listOf(
    RepairGuide(
        id = "s13-ca18det-flash-codes",
        title = "Read the engine codes from the computer lamps, CA18DET",
        cars = S13_CA18,
        signs = "A phone adapter cannot read this car, but its engine computer blinks its own codes. Read them when the engine " +
            "idles badly, stalls, lacks power or will not start.",
        difficulty = Difficulty.Easy,
        time = "30 minutes",
        tools = listOf("Small flat screwdriver", "Screwdrivers for the door sill and kick panel", "Marker", "Paper and pen"),
        parts = emptyList(),
        steps = listOf(
            "Take off the door sill and the kick panel on the passenger's side. The engine computer is behind it. On a swapped car, follow the engine harness to it.",
            "The lamps can face the firewall. If so, unscrew the computer and turn it round, still plugged in.",
            "Find the red lamp, the green lamp, and the small screw. Mark where the screw points.",
            "Turn the key on and leave the engine off.",
            "Gently turn the screw fully clockwise. The lamps flash once, then twice, and so on up to five times, with a pause between groups.",
            "Right after the group of three, turn the screw fully back. That is the stored codes mode.",
            "Read the lamps. Red flashes are the tens and green flashes are the ones, so one red and two green is code 12.",
            "Write each code down and wait for the list to repeat.",
            "Look it up: 11 crank angle sensor, 12 airflow meter, 13 engine temperature sensor, 14 speed sensor, 21 ignition signal, 31 engine computer, 34 knock sensor, 43 throttle sensor, 45 injector leak, and 55 no fault.",
            "Cars made for unleaded fuel add 33 oxygen sensor and 35 exhaust temperature sensor.",
            "Turn the key off, then turn the screw back to your mark. Left elsewhere, it can change the idle.",
        ),
        cautions = listOf(
            "Turn the screw gently, and do not force it past its stops.",
            "Write the codes down before you unplug the battery or pick the group of four flashes, since both erase them.",
            "A code names a circuit, not a bad part. Check the connector and wiring first. No code does not prove that every sensor is good.",
        ),
        source = "https://forums.nicoclub.com/reading-the-fault-codes-on-your-ca18det-180sx-silvia-ecu-t270584.html",
        runsTheEngine = false,
    ),
)
