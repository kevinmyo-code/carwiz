package app.otto.garage.guide

import app.otto.garage.playbook.mitsubishi

private const val MIRAGE_1998_PAGES =
    "https://charm.li/Mitsubishi/1998/Mirage%20Coupe%20DE%20L4-1468cc%201.5L%20SOHC%20MFI/Repair%20and%20Diagnosis"

private val US_MIRAGES = listOf(mitsubishi("Mirage", 1997..2002, liters = 1.5), mitsubishi("Mirage", 1997..2002, liters = 1.8))

internal val CLASSIC_LANCER_ENGINE_GUIDES = listOf(
    RepairGuide(
        id = "ck-lancer-valve-clearance",
        title = "Valve clearance adjustment",
        cars = CK_LANCERS,
        signs = "A steady tick from the top of the engine, a rough idle, or low compression. The single-cam 1.3, 1.5, 1.6, and 1.8 in these cars have " +
            "screw adjusters that need setting by hand.",
        difficulty = Difficulty.Moderate,
        time = "2 hours",
        tools = listOf("Feeler gauges", "Wrench for the locknuts", "Screwdriver", "Spark plug socket", "Socket and bar for the crankshaft bolt", "Torque wrench"),
        parts = listOf("Rocker cover gasket if yours is hard"),
        steps = listOf(
            "Warm the engine until it reaches 176 to 203 degrees Fahrenheit, then stop it. The gaps below are for a hot engine.",
            "Take out all the spark plugs, and remove the rocker cover.",
            "Turn the crankshaft clockwise until the notch on its pulley lines up with the T mark.",
            "Wiggle the rocker arms on cylinders 1 and 4. The cylinder whose intake and exhaust rockers are both loose is the one to start from.",
            "If cylinder 1 is loose, set the intake valves of cylinders 1 and 2, and the exhaust valves of cylinders 1 and 3.",
            "If cylinder 4 is loose, set the intake valves of cylinders 3 and 4, and the exhaust valves of cylinders 2 and 4.",
            "The intake gap is 0.20 millimeters, or 0.008 inches. The exhaust gap is 0.25, or 0.010 inches, on the 1.3 and 1.5, and 0.30, or 0.012 inches, on the 1.6 and 1.8.",
            "To change a gap, loosen the locknut and turn the screw until the feeler gauge drags lightly.",
            "Hold the screw still and tighten the locknut. That is 11 foot-pounds on the 1.3 and 1.5, and 80 inch-pounds on the 1.6 and 1.8. Then check the gap again.",
            "Turn the crankshaft one full turn clockwise, back to the T mark, and set the other group of valves the same way.",
            "Refit the rocker cover. Torque the plugs to 18 foot-pounds, start the engine, and listen.",
        ),
        cautions = listOf(
            "The engine is hot when you work. Wear gloves.",
            "If the engine has hydraulic adjusters, stop. They set themselves. The US Mirage has them, and a twin-cam engine is different too.",
            "Do not drop anything into the plug holes.",
        ),
        source = "$CK_LANCER_MANUAL/11/964g1p34.pdf",
    ),
    RepairGuide(
        id = "ck-lancer-spark-plugs",
        title = "Spark plugs and plug wires",
        cars = CK_LANCERS + US_MIRAGES,
        signs = "A misfire, a rough idle, hard starting, or weak pull. Worn plugs and old plug wires are the cheap things to rule out first.",
        difficulty = Difficulty.Easy,
        time = "45 minutes",
        tools = listOf("Spark plug socket and extension", "Ratchet", "Torque wrench", "Wire gap gauge", "Multimeter"),
        parts = listOf("4 spark plugs of the type for your engine", "Plug wires if one tests bad"),
        steps = listOf(
            "Let the engine cool, and turn the ignition off.",
            "Number the plug wires with tape. The firing order is 1, 3, 4, 2.",
            "Pull one wire off by its cap, never by the wire. Look for cracks and burn marks.",
            "Measure the wire from end to end. More than 22 kilohms means that it is worn out.",
            "Blow the dirt out of the well, then unscrew the plug.",
            "Look at the old plug. Oil, thick soot, or a cracked insulator is a clue to tell Otto.",
            "Get the right plug. A single-cam Lancer 1.3 or 1.5 with fuel injection takes an NGK BP5ES-11, and a 1.6 or 1.8 takes a BKR6E-11. " +
                "A US Mirage 1.8 takes a BKR5E-11. A US Mirage 1.5 takes a BPR5ES-11 up to 1999, and a BPR5EKU from 2000.",
            "Set the gap to 1.0 to 1.1 millimeters, or 0.039 to 0.043 inches, by bending the side electrode. A carburetor engine takes a BP5ES at 0.7 to 0.8 millimeters. " +
                "Do not open up a BPR5EKU. The 2002 manual gives it 0.6 to 0.8 millimeters.",
            "Start the plug by hand until it threads in freely, then torque it to 18 foot-pounds.",
            "Push the wire on until it clicks. Do the other three one at a time, then start the engine.",
        ),
        cautions = listOf(
            "Never work on a hot engine. The threads in the head can strip.",
            "Do not touch a plug wire while the engine runs. The spark can shock you.",
        ),
        source = "$CK_LANCER_MANUAL/16/9616p349.pdf",
    ),
    RepairGuide(
        id = "ck-lancer-rough-idle-check",
        title = "Rough idle: idle motor and compression",
        cars = CK_LANCERS + US_MIRAGES,
        signs = "A rough idle that stays after new plugs and a clean throttle body. Mitsubishi found worn exhaust valve guides that lower compression " +
            "on Mirage 1.5 engines built before December 1997.",
        difficulty = Difficulty.Moderate,
        time = "1 to 2 hours",
        tools = listOf("Compression gauge that screws into the plug hole", "Spark plug socket", "Shop towels", "Oil can", "A helper"),
        parts = emptyList(),
        steps = listOf(
            "On a fuel-injected car, start with an engine at 68 degrees Fahrenheit or colder. Turn the key on but do not start it, and listen at the throttle body.",
            "The idle motor should click or buzz. In that cold, silence points to the motor, its wiring, or the engine computer. " +
                "If the engine is warmer, silence proves nothing.",
            "Now warm the engine to 176 to 203 degrees Fahrenheit, then turn it off. Put it in neutral, or park, with the brake on.",
            "Pull the plug wires off by their caps, and take out all four plugs.",
            "Unplug the crankshaft sensor, or the connector on the distributor if the car has one. That stops the spark and the fuel.",
            "Lay a shop towel over the plug holes and have your helper crank the engine for a moment, to blow out dirt.",
            "Screw the gauge into the first hole. With the gas pedal on the floor, crank until the needle stops rising. Write it down and do the other three.",
            "Injected single-cam engines should read about 178 psi on a 1.3, 192 on a 1.5, 206 on a 1.6, and 199 on a 1.8. The lowest allowed are 125, 137, 157, and 151.",
            "The four cylinders should be within 14 psi of each other.",
            "If one is low, squirt a little oil into that hole and test again. A higher reading points to the rings. No change points to a valve or the head gasket.",
            "Refit the plugs at 18 foot-pounds, the wires, and the connector. Unhook the battery negative cable for 10 seconds to clear the code that this test sets.",
        ),
        cautions = listOf(
            "Stay clear of the plug holes while the engine cranks. Hot fluid can shoot out.",
            "The engine is hot. Wear gloves.",
            "A low reading on a screw-adjusted engine can be a tight valve. Check the valve clearance before you plan a head repair.",
        ),
        source = "$MIRAGE_1998_PAGES/Maintenance/Tune-up%20and%20Engine%20Performance%20Checks/Compression%20Check/Testing%20and%20Inspection/",
    ),
    RepairGuide(
        id = "ck-lancer-timing-belt",
        title = "Timing belt",
        cars = CK_LANCERS + US_MIRAGES,
        signs = "For the single-cam 1.3, 1.5, 1.6, and 1.8 only. Due by age or miles, or unknown on a car you just bought. Mitsubishi's US interval is " +
            "100,000 miles. An old belt can crack, slip, or snap.",
        difficulty = Difficulty.Hard,
        time = "4 to 6 hours",
        tools = listOf(
            "Floor jack, a wood block, and jack stands",
            "Socket set",
            "Torque wrench",
            "Tool to hold the crankshaft pulley",
            "Large screwdriver for the tensioner",
            "Chalk or paint pen",
        ),
        parts = listOf("Timing belt", "Tensioner and spring"),
        steps = listOf(
            "Check that the engine has one camshaft. If it has two, or if it is a V6, a diesel, or a 2.0, stop. Those belts go on in a different way.",
            "Let the engine cool, disconnect the battery negative cable, and chock the wheels. Raise the car onto stands and take off the wheel at the belt end.",
            "Remove the drive belts. Hold the crankshaft still, and remove its bolt and pulley. On a 1.6 or 1.8, photograph which way the flange behind the pulley faces.",
            "Hold the engine up with the jack and a wood block under the oil pan. Then remove the engine mount bracket at the belt end.",
            "Tie the power steering pump aside with its hose still on. Remove what else is in the way, then the upper and lower belt covers.",
            "Thread the crankshaft bolt back in and snug it, so that you can turn the engine. Facing the belt end, turn it clockwise only, until the cam " +
                "sprocket mark meets the mark on the cylinder head and the crank sprocket mark meets the mark on the front case. Take photos of both.",
            "Loosen the tensioner bolt, push the tensioner fully back, and tighten the bolt to hold it there. Take the belt off, and do not turn the cam or the crank.",
            "If the cam did move, do not force it back yet, because a valve can hit a piston. Turn the crank sprocket three teeth counterclockwise from its mark, " +
                "set the cam to its mark, then turn the crank back clockwise to its mark.",
            "Fit the new tensioner and spring the way the old ones sat, push the tensioner fully back, and tighten its bolt. Keep oil and water off the belt and sprockets.",
            "With both marks lined up, fit the belt over the crank, then the water pump if the belt drives it, the cam, and the tensioner. " +
                "Keep the side opposite the tensioner tight.",
            "Push the cam sprocket counterclockwise by hand to take up any slack on that side. Both marks must still line up.",
            "Loosen the tensioner bolt a quarter to a half turn, so its spring pulls the belt tight. Then turn the crankshaft exactly two turns clockwise by hand.",
            "Both marks must line up again, and every tooth must sit in its groove. If a mark is off by even one tooth, take the belt off and start again.",
            "Tighten the tensioner bolt. The Lancer manual shows 18 foot-pounds.",
            "Refit everything in reverse, with the flange the same way round. Torque the crankshaft bolt to the current factory value for your exact engine. " +
                "Turn the engine two turns clockwise by hand before you start it.",
        ),
        cautions = listOf(
            "Never work under a car that is held up by a jack alone. The jack here only holds the engine.",
            "With the belt on, never turn the engine counterclockwise. Never start it with the marks off, because the pistons can bend the valves. " +
                "If you feel a hard stop while you turn it, do not force it.",
            "On a US Mirage 1.5 from 1997 to 2001, ask a dealer about the crankshaft pulley bolt recall, 00V-311 or 01V-340, first. The bolt can come loose.",
            "Do not use the 76 foot-pounds that the 1998 manual gives for the Mirage 1.5 crankshaft bolt. Mitsubishi raised it. A later bulletin gives 97 for a " +
                "12 millimeter bolt with a cast iron pulley, 97 and then 35 to 55 degrees more with a steel plate pulley, and 134 for a 14 millimeter bolt.",
        ),
        source = "$CK_LANCER_MANUAL/11/964g1p34.pdf",
    ),
)
