package app.otto.garage.guide

import app.otto.garage.playbook.CarMatch
import app.otto.model.Fuel

internal val FORD_REPAIR_GUIDES = listOf(
    RepairGuide(
        id = "ecoboost-35-spark-plugs",
        title = "Spark plugs",
        cars = listOf(CarMatch("Ford", setOf("F-150"), 2011..2016, liters = 3.5, fuel = Fuel.Gasoline)),
        signs = "On the 3.5 EcoBoost, worn plugs open up their gap and crack, which causes a stumble under boost and misfire " +
            "codes. Owners change them around 50,000 miles instead of waiting for the longer factory interval.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf(
            "5/8 inch spark plug socket with a magnet or rubber insert",
            "Swivel joint and extensions",
            "Ratchet and torque wrench",
            "Spark plug gap gauge",
            "Compressed air or a shop vacuum",
            "Dielectric grease",
            "Step stool",
        ),
        parts = listOf("Six spark plugs, such as Motorcraft SP-534 or its replacement"),
        steps = listOf(
            "Let the engine cool, then stand on a step stool so you can reach the back of each bank.",
            "Blow or vacuum the dirt away from around each coil before you pull anything.",
            "Work on one cylinder at a time. Unplug the coil connector by lifting its red lock tab gently, remove the coil bolt, and pull the coil straight up.",
            "On the driver side, unplug the connector that sits over the rear coil to make room.",
            "On the passenger side, move the PCV hose and valve aside to reach the front coil.",
            "Loosen the old plug with the 5/8 inch socket and a swivel, then lift it out.",
            "Check the gap on each new plug. Owners report about 0.030 inches.",
            "Thread each new plug in by hand until it seats, then tighten it to Ford's torque value.",
            "Put a little dielectric grease inside each coil boot, push the coil down, refit its bolt, and plug it back in.",
            "Start the engine and confirm it idles smoothly with no check engine light.",
        ),
        cautions = listOf(
            "The heads are aluminum. Start every plug by hand and use a torque wrench.",
            "Skip anti-seize unless the plug maker calls for it. It makes overtightening easy.",
            "The red lock tabs on the coil connectors break easily. If one breaks, make sure the connector still clicks on firmly.",
            "Do one cylinder at a time so coils and connectors stay matched.",
        ),
        source = "https://www.ford-trucks.com/forums/1361086-2011-spark-plug-replacement.html",
    ),
    RepairGuide(
        id = "f150-blend-door-actuator",
        title = "Blend door actuator",
        cars = listOf(CarMatch("Ford", setOf("F-150"), 2009..2014)),
        signs = "On the 2009 to 2014 F-150, a failing blend door actuator clicks or knocks behind the center of the dash, often " +
            "at startup, and one side blows the wrong temperature. On dual-zone trucks, the passenger side actuator is the one you can reach.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf(
            "7 and 8 millimeter sockets and an 8 millimeter wrench",
            "Quarter inch ratchet and a small ratcheting wrench",
            "Plastic trim tool set",
            "Flashlight",
        ),
        parts = listOf("Blend door actuator for your truck's side and climate system"),
        steps = listOf(
            "Pop out the auxiliary port panel near the shifter with a trim tool, unplug it, and remove the hidden 7 millimeter screw behind it.",
            "Remove the rubber trim strip and the two 7 millimeter screws under it.",
            "Snap off the two side trim pieces that hold the vents.",
            "Pull the radio unit forward, unplug its connectors, and unplug the 12 volt outlet.",
            "Remove the CD changer, which is held by four 7 millimeter screws.",
            "Remove the 8 millimeter screw at the front of the actuator, then the rear screw, which you reach by feel.",
            "Lift the actuator out, pry up the red lock on its plug, and unplug it without letting the wire fall behind the dash.",
            "Line up the splines on the new actuator, seat it, and turn it gently until it drops fully in.",
            "Plug it in and press the red lock until it clicks.",
            "Install the front screw first, then the rear screw, and stop as soon as they are snug.",
            "Refit the CD changer, plug everything back in, and refit the trim.",
            "Turn the truck on and run the temperature from cold to hot to confirm the actuator moves and the clicking is gone.",
        ),
        cautions = listOf(
            "The mounting screws go into plastic. Tighten them no more than an eighth of a turn past snug, or they strip.",
            "Keep hold of the actuator wire. If it drops behind the dash it is hard to fish out.",
            "On dual-zone trucks, the driver side actuator needs the dash out. That one is a shop job.",
        ),
        source = "https://www.1aauto.com/how-to-replace-blend-door-actuator-2009-2014-ford-f-150/video/61252",
    ),
    RepairGuide(
        id = "f150-iwe-vacuum-leak",
        title = "Front hub grinding from an IWE vacuum leak",
        cars = listOf(CarMatch("Ford", setOf("F-150"), 2015..2020)),
        signs = "On four wheel drive F-150s, the front hubs are held unlocked by vacuum. A leak lets them half engage, so you " +
            "hear grinding or ratcheting from a front wheel in two wheel drive, often at low speed or when turning.",
        difficulty = Difficulty.Moderate,
        time = "1 to 3 hours",
        tools = listOf(
            "Hand vacuum pump with a gauge",
            "Floor jack and jack stands",
            "Flashlight",
            "Wheel chocks",
        ),
        parts = listOf(
            "Updated vacuum check valve, Ford FL3Z-3A788-B, if the leak is there",
            "Vacuum hose and connectors, or the failed part your test finds",
        ),
        steps = listOf(
            "Confirm the pattern. The noise comes from a front wheel in two wheel drive and stops in four wheel drive.",
            "Park on level ground in two wheel drive, shut the engine off, and chock the rear wheels.",
            "Find the small vacuum hose that runs to the back of each front hub.",
            "Pull the hose off one hub, connect the hand pump to the hub, and pump it to vacuum.",
            "Watch the gauge for a minute. If the vacuum bleeds off, that hub's IWE is leaking and needs replacing.",
            "If both hubs hold vacuum, test back along the lines one section at a time toward the engine until a section will not hold.",
            "Check the vacuum reservoir, the check valve, and the solenoid on the way, since all three are common leak points.",
            "Replace the leaking part or the cracked line, and push every connection fully on.",
            "Drive in two wheel drive and listen for the grinding to be gone.",
        ),
        cautions = listOf(
            "Never get under the truck on a jack alone. Use jack stands.",
            "The plastic vacuum lines get brittle. Pull them off gently.",
            "Unplugging the IWE solenoid locks the hubs and stops the grinding, but it is only a stopgap and costs some fuel economy.",
            "Do not ignore the grinding for long. It wears the hub teeth.",
        ),
        source = "https://www.ford-trucks.com/forums/1579989-iwe-solutions.html",
    ),
)
