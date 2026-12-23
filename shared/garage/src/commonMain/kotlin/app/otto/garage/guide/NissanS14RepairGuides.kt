package app.otto.garage.guide

import app.otto.garage.playbook.CarMatch

private val EARLY_S14_KA24DE = listOf(CarMatch("Nissan", S14_NAMES, 1995..1995, liters = 2.4))

internal val NISSAN_S14_REPAIR_GUIDES: List<RepairGuide> = listOf(
    RepairGuide(
        id = "s14-ka24de-throttle-position-sensor",
        title = "Set the throttle position sensor, 1995-1998 240SX",
        cars = S14_KA24DE,
        signs = "The sensor holds a switch that tells the computer your foot is off the pedal. Set wrong, it can store P0120, P0510, " +
            "P1447, P1705, or the gear codes P0731 to P0734, and leave the idle high.",
        difficulty = Difficulty.Moderate,
        time = "1 hour",
        tools = listOf("Multimeter with thin probes", "Feeler gauges, 0.010 and 0.016 inch", "Socket or screwdriver for the sensor bolts"),
        parts = emptyList(),
        steps = listOf(
            "Warm the engine fully, then switch it off.",
            "Find the throttle sensor on the throttle body and unplug the connector of its closed throttle switch.",
            "That plug has three pins. Set the meter to ohms and connect it to the middle pin and the end pin nearer the sensor's other plug. The far end pin is the full throttle switch. With the throttle closed the meter should read close to zero.",
            "Slide the 0.010 inch feeler gauge between the throttle stop screw and the stop on the throttle. Keep your hands off the throttle itself. The meter should still read close to zero.",
            "Swap in the 0.016 inch gauge. The meter should now read open.",
            "If either test fails, loosen the sensor's bolts, turn the sensor a little, and try both gauges again.",
            "Tighten the bolts, then repeat both tests two or three times, since the sensor can move as you tighten it.",
            "Plug the connector back in.",
            "Teach the computer the new idle position. Start the engine and warm it fully, then switch it off.",
            "Turn the key on for at least 5 seconds, then off for at least 10. Nissan repeats that up to 16 times, until its own tool shows the switch as on. With no such tool, do all 16.",
            "Clear the codes, start the engine, and see that the idle is back to normal.",
        ),
        cautions = listOf(
            "Never turn the throttle stop screw. The factory set it.",
            "The engine is hot for this job. Keep your hands off the exhaust and the hoses.",
            "Do not skip the key steps, or the idle can stay high.",
        ),
        source = "https://charm.li/Nissan-Datsun/1998/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/TPS%20-%20Adjustment%20Procedure%20Revised/",
    ),
    RepairGuide(
        id = "s14-ka24de-coolant-bleed",
        title = "Bleed trapped air from the cooling system, 1995 240SX",
        cars = EARLY_S14_KA24DE,
        signs = "If a 1995 240SX runs hot, the cause may be trapped air. Nissan's bulletin NTB94-081 covers early cars, up to number " +
            "SW011903 at the end of the VIN, and says to bleed the system before you replace any part.",
        difficulty = Difficulty.Easy,
        time = "30 minutes, plus an hour to cool if it needs a second try",
        tools = listOf("Funnel", "Clean container to mix coolant"),
        parts = listOf("Coolant, mixed half and half with water"),
        steps = listOf(
            "With the engine cold, look for leaks, wet spots, and loose hose clamps, and fix those first.",
            "Take the radiator cap off. The radiator should be full to the top, and the plastic tank should be within an inch of its maximum line. Top up both with the mix.",
            "Put the radiator cap back on.",
            "Start the engine, set the heater to full hot, and let it idle for 30 seconds.",
            "With the car in park or neutral, hold 3,000 rpm for 5 minutes and watch the gauge.",
            "If the gauge stays in the middle, you are done.",
            "If it climbs past the middle, or coolant pushes into the plastic tank, switch off at once. Leave the cap on and wait an hour.",
            "Once it is cool, top up both and do the test one more time.",
            "If it runs hot again, stop. Trapped air is not the cause, so have a shop check the thermostat, the fan, the pump, and the head gasket.",
        ),
        cautions = listOf(
            "Never open the radiator cap on a hot engine. Hot coolant causes serious burns.",
            "Set the parking brake before you rev the engine.",
            "Coolant is poisonous to pets and children. Wipe up spills.",
        ),
        source = "https://charm.li/Nissan-Datsun/1995/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Cooling%20System%20-%20Engine%20Overheats/",
    ),
)
