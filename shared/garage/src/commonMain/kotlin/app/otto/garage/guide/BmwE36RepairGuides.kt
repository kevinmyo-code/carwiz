package app.otto.garage.guide

import app.otto.garage.playbook.E36_M3
import app.otto.garage.playbook.E36_SIXES

internal val BMW_E36_REPAIR_GUIDES = listOf(
    RepairGuide(
        id = "e36-water-pump-thermostat",
        title = "Water pump, thermostat, and cooling hoses",
        cars = E36_SIXES + E36_M3,
        signs = "On the E36, the water pump, thermostat, hoses, and plastic radiator parts wear out with age, so the engine runs " +
            "hot, the coolant level drops, or the heater goes cold.",
        difficulty = Difficulty.Moderate,
        time = "Plan a day the first time, plus 24 hours if you use sealant",
        tools = listOf(
            "10, 13, and 19 millimeter sockets",
            "32 millimeter fan wrench and a pulley holder",
            "16 millimeter wrench and 8 millimeter hex key for the belt tensioners",
            "6 millimeter driver for the hose clamps",
            "Two M6 bolts about 3 inches long, to push the pump out",
            "Phillips screwdriver, a drain pan, and a plastic bag to cover the alternator",
        ),
        parts = listOf(
            "Water pump with a new O-ring",
            "Thermostat, BMW 11531733803, and a housing gasket. If the engine has overheated, BMW says to replace the housing too",
            "Upper and lower radiator hoses",
            "Expansion tank or radiator, if it is old or cracked",
            "BMW coolant and distilled water, mixed half and half before you pour. BMW says that coolant poured in unmixed damages the water pump",
        ),
        steps = listOf(
            "With the engine fully cold, get the radio code, disconnect the battery, and remove the radiator cover, the air filter box, and the alternator air duct.",
            "Cover the alternator with plastic. Drain the radiator at its Phillips screw, and the engine block at its 19 millimeter plug on the exhaust side, between cylinders 4 and 5. On some cars an oxygen sensor is in the way of the block plug.",
            "Remove the upper and lower hoses, and the fan with the 32 millimeter wrench and the pulley holder. The fan nut has a left-hand " +
                "thread, so turn it clockwise to loosen it. Then release the two rivets on the fan shroud.",
            "Take off the drive belts, and remove the four 10 millimeter bolts on the water pump pulley.",
            "Remove the four 10 millimeter nuts on the pump. Turn the two long M6 bolts into the pump evenly to push it out.",
            "Remove the thermostat housing. It has three 10 millimeter bolts and a 13 millimeter bolt that also holds the lift hook. Note which way the old thermostat faces.",
            "Clean the sealing faces. Fit the new pump and O-ring, then the new thermostat and gasket, facing the same way as the old one. " +
                "BMW says the thermostat vent goes with the arrow facing up. Tighten the pump nuts and the 10 millimeter thermostat " +
                "bolts to 10 newton meters.",
            "Refit the drain screw and the block plug with new seals. BMW gives 2.5 newton meters for the screw and 25 for the plug. " +
                "Then refit the pulley, belts, hoses, shroud, and fan. With the engine cold, leave at least a quarter inch between " +
                "the upper hose and the oil filter housing, because the hose swells when it is hot and can rub through.",
            "To bleed the system, put the front of the car on ramps and reconnect the battery. Switch the ignition on with the engine off, and set the heater to its hottest with the fan on low.",
            "Open the reservoir cap, and the plastic vent screw beside it on the tank. Then look on top of the hose connection next to the oil " +
                "filter lid. BMW shows a second vent screw there on M52 engines. If your engine has it, open it too. Add coolant slowly " +
                "until it comes out of the vents without bubbles, then close the vents and the cap.",
            "Run the engine at 1,000 to 1,500 rpm until it is fully warm, and watch the gauge. It should settle in the middle.",
            "Let the engine cool completely, then check the level and top it up.",
        ),
        cautions = listOf(
            "Never open the cap or the bleed screw on a hot engine.",
            "If you go under the car, it must sit on ramps or jack stands. Never work under it on a jack alone.",
            "If the gauge climbs past the middle, switch the engine off at once. Air may be trapped. BMW shops now fill a drained system with a vacuum tool for that reason.",
            "An aluminum thermostat housing may need sealant on its outer edge. If you use it, wait 24 hours before you add coolant.",
            "Coolant is poisonous to pets and children. Catch all of it.",
        ),
        source = "https://grassrootsmotorsports.com/forum/grm/e36-cooling-system-overhaul-notes/13016/page1",
    ),
    RepairGuide(
        id = "e36-spark-plugs",
        title = "Spark plugs and ignition coils",
        cars = E36_SIXES + E36_M3,
        signs = "On E36 sixes, worn spark plugs or oil in the plug wells cause a rough idle, a stumble under load, and misfire " +
            "codes.",
        difficulty = Difficulty.Easy,
        time = "1 to 2 hours",
        tools = listOf(
            "Spark plug socket with a rubber insert, and a swivel",
            "Ratchet, extension, and a breaker bar",
            "Small flathead screwdriver",
            "Torque wrench",
            "Paper towels",
        ),
        parts = listOf(
            "Six spark plugs of the type listed for your car",
            "Valve cover gasket set, if you find oil in the plug wells",
        ),
        steps = listOf(
            "Switch the ignition off, take the key out, and let the engine go cold. Pry the two small caps out of each plastic engine cover, remove the four nuts, and lift the covers off.",
            "Lift the metal clip on each coil plug, and slide the plug out. Bend the wiring as little as you can.",
            "Release the clip that holds the wires in the middle channel.",
            "Remove the two fasteners on each coil, and pull the coils out. BMW shows a ground strap at the coils for cylinders 1 and 6, " +
                "and on metal covers one between cylinders 2 and 3. Note where every strap goes.",
            "If there is oil in a plug well, soak it up with paper towels before you loosen the plug.",
            "Remove the old plugs, and keep them in order. Light brown and dry is good. A wet, oily, or white plug points to a problem in that cylinder.",
            "Start each new plug by hand, without anti-seize. Then tighten it to 30 newton meters, give or take 3, which is about " +
                "22 foot-pounds.",
            "Refit the coils and every ground strap, then the plugs, the wire clip, and the covers.",
        ),
        cautions = listOf(
            "Put every ground strap back exactly where it was. The engine can run badly without them.",
            "Never touch a coil or its plug with the ignition on. BMW warns that the voltage there can kill.",
            "The cylinder head is aluminum. A cross-threaded plug damages it.",
            "Do not drop the small cover caps into the engine bay.",
        ),
        source = "https://www.pelicanparts.com/BMW/techarticles/E36-Spark-Plugs/E36-Spark-Plugs.htm",
    ),
    RepairGuide(
        id = "e36-valve-cover-gasket",
        title = "Valve cover gasket",
        cars = E36_SIXES + E36_M3,
        signs = "On E36 sixes, the valve cover gasket hardens and leaks, so you smell burning oil, see oil on the side of the " +
            "engine, or find oil in the spark plug wells.",
        difficulty = Difficulty.Moderate,
        time = "Plan an afternoon",
        tools = listOf(
            "Socket set with a small ratchet",
            "Small flathead screwdriver",
            "Rubber mallet",
            "Torque wrench that reads inch-pounds",
            "Plastic scraper",
        ),
        parts = listOf(
            "Valve cover gasket with the two inner plug well gaskets",
            "New rubber washers for the 15 cover nuts",
            "High-temperature RTV sealant",
        ),
        steps = listOf(
            "Switch the ignition off, take the key out, and let the engine go cold. Pry the caps out of the plastic engine covers, remove the four nuts, and lift the covers off.",
            "Unclip and unplug the six coils, and release the wire clip in the middle.",
            "Remove the coils. Note which ones have ground straps to the cylinder head.",
            "Open the wiring box, move the wiring aside, and unclip the vent hose from the cover.",
            "Remove the 15 cover nuts, and note which ones hold ground straps. The rear nut, under the wipers, may need a small ratchet.",
            "Tap the cover with a rubber mallet to free it, and lift it off.",
            "Clean the old gasket off both faces without scratching them.",
            "Put sealant on the seam where the VANOS unit or front timing cover meets the head, and a small bead at the rear of the cover.",
            "Set the new gasket on the head, and the two inner gaskets around the middle plug wells.",
            "Lower the cover, fit new rubber washers, and tighten the nuts a little at a time, crosswise from the center outward, " +
                "to 10 newton meters, which is about 89 inch-pounds.",
            "Refit the coils, every ground strap, the wiring, and the covers. Give the sealant at least an hour to set, then run the engine and look for leaks.",
        ),
        cautions = listOf(
            "Never touch a coil or its plug with the ignition on. BMW warns that the voltage there can kill.",
            "89 is the inch-pound figure. Never set a foot-pound wrench to 89.",
            "Put every ground strap back where it was. The engine can run badly without them.",
            "Keep old gasket pieces out of the engine.",
        ),
        source = "https://www.pelicanparts.com/BMW/techarticles/E36-valve-cover/E36-Valve-Cover.htm",
    ),
)
