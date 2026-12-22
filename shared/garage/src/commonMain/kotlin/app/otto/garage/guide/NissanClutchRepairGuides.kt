package app.otto.garage.guide

internal val NISSAN_CLUTCH_REPAIR_GUIDES: List<RepairGuide> = listOf(
    RepairGuide(
        id = "240sx-clutch-bleed",
        title = "Bleed the clutch at both bleeders, 240SX with a manual gearbox",
        cars = S13_KA24E + KA24DE,
        signs = "A clutch pedal that sinks to the floor, feels soft, or will not come back has air in it or a leak. This car has a second " +
            "bleeder that is easy to miss, and air trapped there can keep the pedal dead through hours of bleeding.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours with a helper",
        tools = listOf("Jack and stands", "Wrench for the bleeders", "Clear vinyl tube", "Bottle to catch fluid", "Rags"),
        parts = listOf("Fresh brake fluid of the kind on the reservoir cap"),
        steps = listOf(
            "Look for the leak first. Fluid on the firewall at the clutch master cylinder, under the hood or inside above the pedal, means the master. Fluid at the rubber boot of the slave cylinder, at the gearbox, means the slave. Fix that before you bleed.",
            "Raise the front on stands on level ground, with the rear wheels chocked.",
            "Find both bleeders. One is on the slave cylinder. The other is on the clutch pipe connector, the small block where the pipe meets the hose. Some owners have taken that block out, and then there is only the slave to bleed.",
            "Fill the clutch reservoir with fresh fluid, and never let it run dry while you work.",
            "Push the clear tube onto the slave's bleeder and put its other end in the bottle.",
            "Have a helper press the pedal slowly all the way several times, then hold it down.",
            "Open the bleeder, let the fluid and air out, and close it before the pedal comes up. Repeat until no bubbles come.",
            "Move the tube to the second bleeder and do the same.",
            "Go back and forth between the two several times. Nissan's 1998 book starts with the second bleeder and its older books start with the slave, so the repeats matter more than the order.",
            "Tighten both bleeders, top up the reservoir, and wipe everything dry.",
            "With the engine off, press the pedal. It should feel firm and come back by itself. Look for leaks, then lower the car and try the gears before you drive.",
        ),
        cautions = listOf(
            "Never work under a car held up by a jack alone.",
            "The rubber boot on the slave is only a dust cover. A torn boot that is dry is not a leak.",
            "Brake fluid strips paint and hurts eyes. Wear eye protection and rinse spills with water.",
            "If the pedal still sinks with no air left, the master or the slave is bad inside. Do not drive a car whose clutch will not release.",
        ),
        source = "https://charm.li/Nissan-Datsun/1998/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Clutch/Service%20and%20Repair/Clutch%20Bleeding%20Procedure/",
        runsTheEngine = false,
    ),
)
